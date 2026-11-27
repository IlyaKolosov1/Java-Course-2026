package ru.kolosov.lab3.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.kolosov.lab3.exception.ItemNotFoundException;
import ru.kolosov.lab3.model.ItemEntity;
import ru.kolosov.lab3.repository.ItemRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DefaultItemServiceTest {
    @Mock
    private ItemRepository repository;

    @InjectMocks
    private DefaultItemService service;

    @Test
    void saveReturnsCreatedId() {
        when(repository.save(any(ItemEntity.class))).thenReturn(5);

        int id = service.save("Тетрадь", 10);

        assertEquals(5, id);
        ArgumentCaptor<ItemEntity> captor = ArgumentCaptor.forClass(ItemEntity.class);
        verify(repository).save(captor.capture());
        ItemEntity item = captor.getValue();
        assertNull(item.getId());
        assertEquals("Тетрадь", item.getName());
        assertEquals(10, item.getQuantity());
    }

    @Test
    void savePropagatesRepositoryError() {
        RuntimeException error = new RuntimeException("База недоступна");
        when(repository.save(any(ItemEntity.class))).thenThrow(error);

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> service.save("Тетрадь", 10));

        assertSame(error, exception);
    }

    @Test
    void findByIdReturnsItem() {
        ItemEntity item = new ItemEntity(5, "Тетрадь", 10);
        when(repository.findById(5)).thenReturn(item);

        assertSame(item, service.findById(5));
        verify(repository).findById(5);
    }

    @Test
    void findByIdThrowsWhenItemIsMissing() {
        when(repository.findById(5)).thenReturn(null);

        ItemNotFoundException exception = assertThrows(ItemNotFoundException.class,
                () -> service.findById(5));

        assertEquals("Товар с id 5 не найден", exception.getMessage());
    }

    @Test
    void findByNameReturnsItem() {
        ItemEntity item = new ItemEntity(5, "Тетрадь", 10);
        when(repository.findByName("Тетрадь")).thenReturn(item);

        assertSame(item, service.findByName("Тетрадь"));
        verify(repository).findByName("Тетрадь");
    }

    @Test
    void findByNameThrowsWhenItemIsMissing() {
        when(repository.findByName("Тетрадь")).thenReturn(null);

        ItemNotFoundException exception = assertThrows(ItemNotFoundException.class,
                () -> service.findByName("Тетрадь"));

        assertEquals("Товар с именем Тетрадь не найден", exception.getMessage());
    }

    @Test
    void findAllReturnsItems() {
        List<ItemEntity> items = List.of(new ItemEntity(5, "Тетрадь", 10));
        when(repository.findAll()).thenReturn(items);

        assertSame(items, service.findAll());
        verify(repository).findAll();
    }

    @Test
    void findAllReturnsEmptyList() {
        when(repository.findAll()).thenReturn(List.of());

        assertTrue(service.findAll().isEmpty());
    }

    @Test
    void updateChangesExistingItem() {
        ItemEntity item = new ItemEntity(5, "Тетрадь", 12);
        when(repository.update(item)).thenReturn(true);

        service.update(item);

        verify(repository).update(item);
    }

    @Test
    void updateThrowsWhenItemIsMissing() {
        ItemEntity item = new ItemEntity(5, "Тетрадь", 12);
        when(repository.update(item)).thenReturn(false);

        ItemNotFoundException exception = assertThrows(ItemNotFoundException.class,
                () -> service.update(item));

        assertEquals("Товар с id 5 не найден", exception.getMessage());
    }

    @Test
    void updateRejectsNullItem() {
        assertThrows(IllegalArgumentException.class, () -> service.update(null));
        verifyNoInteractions(repository);
    }

    @Test
    void updateRejectsItemWithoutId() {
        ItemEntity item = new ItemEntity("Тетрадь", 12);

        assertThrows(IllegalArgumentException.class, () -> service.update(item));
        verifyNoInteractions(repository);
    }

    @Test
    void deleteByIdCallsRepository() {
        service.deleteById(5);

        verify(repository).deleteById(5);
    }

    @Test
    void deleteByIdCanBeRepeatedForMissingItem() {
        service.deleteById(5);
        service.deleteById(5);

        verify(repository, times(2)).deleteById(5);
    }
}
