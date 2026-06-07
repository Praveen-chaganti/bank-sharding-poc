package com.example.bank.service;

import com.example.bank.dto.CreateCustomerRequest;
import com.example.bank.dto.CustomerResponse;
import com.example.bank.dto.MoveRegionRequest;
import com.example.bank.entity.Customer;
import com.example.bank.exception.NotFoundException;
import com.example.bank.repository.CustomerRepository;
import com.example.bank.sharding.ShardContext;
import com.example.bank.sharding.ShardInfo;
import com.example.bank.sharding.ShardKeyResolver;
import com.example.bank.sharding.ShardLookupRepository;
import java.util.Optional;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {
    private final CustomerRepository customerRepository;
    private final ShardLookupRepository shardLookupRepository;
    private final ShardKeyResolver shardKeyResolver;

    public CustomerService(CustomerRepository customerRepository,
                           ShardLookupRepository shardLookupRepository,
                           ShardKeyResolver shardKeyResolver) {
        this.customerRepository = customerRepository;
        this.shardLookupRepository = shardLookupRepository;
        this.shardKeyResolver = shardKeyResolver;
    }

    @Transactional
    public CustomerResponse createCustomer(CreateCustomerRequest request) {
        String normalizedRegion = shardKeyResolver.normalizeRegion(request.region());
        int shardId = shardKeyResolver.resolveShardId(request.customerId());
        String shardKey = normalizedRegion + "_SHARD_" + shardId;

        shardLookupRepository.upsert(request.customerId(), request.email(), normalizedRegion, shardId, shardKey, "ACTIVE");

        try {
            ShardContext.setShard(shardKey);
            Customer customer = new Customer();
            customer.setCustomerId(request.customerId());
            customer.setFullName(request.fullName());
            customer.setEmail(request.email());
            customer.setRegion(normalizedRegion);
            customer.setBalance(request.balance());
            Customer saved = customerRepository.save(customer);
            return toResponse(saved, shardKey);
        } finally {
            ShardContext.clear();
        }
    }

    @Cacheable(value = "customers", key = "#customerId")
    @Transactional(readOnly = true)
    public CustomerResponse getCustomer(Long customerId) {
        ShardInfo shardInfo = shardLookupRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new NotFoundException("Shard mapping not found for customerId=" + customerId));
        return readFromShard(customerId, shardInfo.shardKey());
    }

    @Transactional(readOnly = true)
    public CustomerResponse getCustomerByEmail(String email) {
        Long customerId = shardLookupRepository.findCustomerIdByEmail(email)
                .orElseThrow(() -> new NotFoundException("Customer email lookup not found: " + email));
        return getCustomer(customerId);
    }

    @CacheEvict(value = "customers", key = "#customerId")
    @Transactional
    public CustomerResponse moveCustomerRegion(Long customerId, MoveRegionRequest request) {
        ShardInfo current = shardLookupRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new NotFoundException("Shard mapping not found for customerId=" + customerId));

        CustomerResponse existing = readFromShard(customerId, current.shardKey());
        String newRegion = shardKeyResolver.normalizeRegion(request.newRegion());

        if (!request.migrateShard()) {
            try {
                ShardContext.setShard(current.shardKey());
                Customer customer = customerRepository.findById(customerId).orElseThrow();
                customer.setRegion(newRegion); // profile region changes, physical shard does not
                return toResponse(customerRepository.save(customer), current.shardKey());
            } finally {
                ShardContext.clear();
            }
        }

        int newShardId = shardKeyResolver.resolveShardId(customerId);
        String newShardKey = newRegion + "_SHARD_" + newShardId;

        // POC migration: copy then update lookup then delete old copy. Production should use outbox, lock, checksum, idempotency.
        try {
            ShardContext.setShard(newShardKey);
            Customer migrated = new Customer();
            migrated.setCustomerId(existing.customerId());
            migrated.setFullName(existing.fullName());
            migrated.setEmail(existing.email());
            migrated.setRegion(newRegion);
            migrated.setBalance(existing.balance());
            customerRepository.save(migrated);
        } finally {
            ShardContext.clear();
        }

        shardLookupRepository.upsert(customerId, existing.email(), newRegion, newShardId, newShardKey, "ACTIVE");

        try {
            ShardContext.setShard(current.shardKey());
            customerRepository.deleteById(customerId);
        } finally {
            ShardContext.clear();
        }

        return readFromShard(customerId, newShardKey);
    }

    private CustomerResponse readFromShard(Long customerId, String shardKey) {
        try {
            ShardContext.setShard(shardKey);
            Customer customer = customerRepository.findById(customerId)
                    .orElseThrow(() -> new NotFoundException("Customer not found on " + shardKey));
            return toResponse(customer, shardKey);
        } finally {
            ShardContext.clear();
        }
    }

    private CustomerResponse toResponse(Customer c, String shardKey) {
        return new CustomerResponse(c.getCustomerId(), c.getFullName(), c.getEmail(), c.getRegion(), shardKey, c.getBalance());
    }
}
