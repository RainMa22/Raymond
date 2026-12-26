package me.rainma22.raymond.llm.helpers;

import org.junit.jupiter.api.Test;

import me.rainma22.raymond.llm.helpers.DroppingDeque;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DroppingDequeTest {

    @Test
    void dropsOldestWhenAddingToTail() {
        DroppingDeque<Integer> deque = new DroppingDeque<>(3);
        assertTrue(deque.add(1));
        deque.addLast(2);
        assertTrue(deque.offer(3));
        assertTrue(deque.offerLast(4));
        assertEquals(List.of(2, 3, 4), List.copyOf(deque));
        assertEquals(3, deque.size());
    }

    @Test
    void dropsOppositeEndWhenAddingToHead() {
        DroppingDeque<Integer> deque = new DroppingDeque<>(3);
        deque.addFirst(1);
        deque.push(2);
        assertTrue(deque.offerFirst(3));
        deque.addFirst(4);
        assertEquals(List.of(4, 3, 2), List.copyOf(deque));
        assertEquals(3, deque.size());
    }

    @Test
    void addAllKeepsMostRecentEntries() {
        DroppingDeque<String> deque = new DroppingDeque<>(2);
        assertTrue(deque.addAll(List.of("a", "b", "c", "d")));
        assertEquals(List.of("c", "d"), List.copyOf(deque));
    }

    @Test
    void zeroCapacityDropsEverything() {
        DroppingDeque<String> deque = new DroppingDeque<>(0);
        assertFalse(deque.add("a"));
        assertFalse(deque.offerFirst("b"));
        deque.addLast("c");
        assertFalse(deque.addAll(List.of("d", "e")));
        assertTrue(deque.isEmpty());
        assertEquals(0, deque.size());
    }

    @Test
    void negativeCapacityThrows() {
        assertThrows(IllegalArgumentException.class, () -> new DroppingDeque<>(-1));
    }

    @Test
    void nullElementDoesNotEvictExisting() {
        DroppingDeque<String> deque = new DroppingDeque<>(2);
        deque.add("a");
        deque.add("b");
        assertThrows(NullPointerException.class, () -> deque.add(null));
        assertThrows(NullPointerException.class, () -> deque.addFirst(null));
        assertEquals(List.of("a", "b"), List.copyOf(deque));
    }
}
