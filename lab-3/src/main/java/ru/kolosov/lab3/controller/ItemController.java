package ru.kolosov.lab3.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.kolosov.lab3.dto.ItemRequest;
import ru.kolosov.lab3.model.ItemEntity;
import ru.kolosov.lab3.service.ItemService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/items")
public class ItemController {
    private final ItemService service;

    public ItemController(ItemService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Integer> save(@Valid @RequestBody ItemRequest request) {
        int id = service.save(request.getName(), request.getQuantity());
        return ResponseEntity.created(URI.create("/items/" + id)).body(id);
    }

    @GetMapping("/{id}")
    public ItemEntity findById(@PathVariable("id") int id) {
        return service.findById(id);
    }

    @GetMapping(params = "name")
    public ItemEntity findByName(@RequestParam("name") String name) {
        return service.findByName(name);
    }

    @GetMapping
    public List<ItemEntity> findAll() {
        return service.findAll();
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> update(@PathVariable("id") int id,
                                       @Valid @RequestBody ItemRequest request) {
        service.update(new ItemEntity(id, request.getName(), request.getQuantity()));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteById(@PathVariable("id") int id) {
        service.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
