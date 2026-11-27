package ru.kolosov.lab3.repository;

import ru.kolosov.lab3.model.ItemEntity;

import java.util.List;

public interface ItemRepository {
    int save(ItemEntity item);
    ItemEntity findById(int id);
    ItemEntity findByName(String name);
    List<ItemEntity> findAll();
    boolean update(ItemEntity item);
    void deleteById(int id);
}
