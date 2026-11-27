package ru.kolosov.lab3.service;

import org.springframework.stereotype.Service;
import ru.kolosov.lab3.exception.ItemNotFoundException;
import ru.kolosov.lab3.model.ItemEntity;
import ru.kolosov.lab3.repository.ItemRepository;

import java.util.List;

@Service
public class DefaultItemService implements ItemService {
    private final ItemRepository repository;

    public DefaultItemService(ItemRepository repository) {
        this.repository = repository;
    }

    @Override
    public int save(String name, int quantity) {
        return repository.save(new ItemEntity(name, quantity));
    }

    @Override
    public ItemEntity findById(int id) {
        ItemEntity item = repository.findById(id);
        if (item == null) {
            throw new ItemNotFoundException("Товар с id " + id + " не найден");
        }
        return item;
    }

    @Override
    public ItemEntity findByName(String name) {
        ItemEntity item = repository.findByName(name);
        if (item == null) {
            throw new ItemNotFoundException("Товар с именем " + name + " не найден");
        }
        return item;
    }

    @Override
    public List<ItemEntity> findAll() {
        return repository.findAll();
    }

    @Override
    public void update(ItemEntity item) {
        if (item == null || item.getId() == null) {
            throw new IllegalArgumentException("Для обновления нужны товар и его id");
        }
        // Репозиторий возвращает false, если обновлять нечего. Сервис сообщает об этом исключением.
        if (!repository.update(item)) {
            throw new ItemNotFoundException("Товар с id " + item.getId() + " не найден");
        }
    }

    @Override
    public void deleteById(int id) {
        repository.deleteById(id);
    }
}
