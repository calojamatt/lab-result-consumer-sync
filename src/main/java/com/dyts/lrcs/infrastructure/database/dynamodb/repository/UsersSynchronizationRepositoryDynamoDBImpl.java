/*
 * Development and Technologies Solutions S.A.S - D&TS
 * www.dytssol.com
 *
 * Copyright © 2015 - 2022
 * All right reserved.
 *
 * lab-result-consumer-sync
 * UsersSyncronizationRepositoryDynamoDB
 */
package com.dyts.lrcs.infrastructure.database.dynamodb.repository;

import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBMapper;
import com.dyts.lrcs.infrastructure.database.dynamodb.datamodel.UsersSynchronizationItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository class to manage the database operations
 *
 * @author <a href:"carlos.maturana@dytssol.com">Carlos Maturana</a>
 * @version 1.0.0
 * @created 5/05/22 23
 * @since 1.0.0
 */
@RequiredArgsConstructor
@Repository
public class UsersSynchronizationRepositoryDynamoDBImpl implements UsersSynchronizationRepositoryDynamoDB {

    /** the dynamodb object to perform database operations */
    private final DynamoDBMapper dynamoDBMapper;


    public UsersSynchronizationItem findUserByDni(String dni) {

        return this.dynamoDBMapper.load(UsersSynchronizationItem.class, dni);
    }

    @Override
    public <S extends UsersSynchronizationItem> S save(S var1) {
        var1.setUser(var1.getDocumentType().concat(var1.getDni()));
        dynamoDBMapper.save(var1);
        return var1;
    }

    @Override
    public <S extends UsersSynchronizationItem> Iterable<S> saveAll(Iterable<S> var1) {
        var1.forEach(this::save);
        return var1;
    }

    @Override
    public Optional<UsersSynchronizationItem> findById(String var1) {
        return Optional.empty();
    }

    @Override
    public boolean existsById(String var1) {
        return false;
    }

    @Override
    public Iterable<UsersSynchronizationItem> findAll() {
        return null;
    }

    @Override
    public Iterable<UsersSynchronizationItem> findAllById(Iterable<String> var1) {
        return null;
    }

    @Override
    public long count() {
        return 0;
    }

    @Override
    public void deleteById(String var1) {

    }

    @Override
    public void delete(UsersSynchronizationItem var1) {

    }

    @Override
    public void deleteAll(Iterable<? extends UsersSynchronizationItem> var1) {

    }

    @Override
    public void deleteAll() {

    }
}
