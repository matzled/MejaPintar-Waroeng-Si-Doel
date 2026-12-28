package com.mejapintar.repository;

import com.mejapintar.exception.DatabaseException;
import java.util.List;

public interface Repository<T> {
    T save(T entity) throws DatabaseException;
    T findById(int id) throws DatabaseException;
    List<T> findAll() throws DatabaseException;
}
