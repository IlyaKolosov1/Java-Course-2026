package ru.kolosov.lab3.service;

import ru.kolosov.lab3.model.ItemEntity;

import java.util.List;

public interface ItemService {
    int save(String name, int quantity);
    ItemEntity findById(int id);
    ItemEntity findByName(String name);
    List<ItemEntity> findAll();
    void update(ItemEntity item);
    void deleteById(int id);
}
