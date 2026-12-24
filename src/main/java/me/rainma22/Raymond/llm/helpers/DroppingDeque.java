package me.rainma22.Raymond.llm.helpers;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.Iterator;
import java.util.Objects;

/**
 * A bounded {@link Deque} backed by an {@link ArrayDeque} that drops the oldest
 * element at the opposite end when inserting past the {@code nEntry} limit.
 *
 * <p>Null elements are not permitted, matching {@link ArrayDeque}.
 *
 * @param <T> the type of elements held in this deque
 */
public class DroppingDeque<T> implements Deque<T> {
    private final int nEntry;
    private final Deque<T> deque;

    public DroppingDeque(int nEntry) {
        if (nEntry < 0) {
            throw new IllegalArgumentException("nEntry must be non-negative: " + nEntry);
        }
        this.nEntry = nEntry;
        this.deque = new ArrayDeque<>(nEntry);
    }

    @Override
    public void clear() {
        deque.clear();
    }

    @Override
    public boolean containsAll(Collection<?> c) {
        return deque.containsAll(c);
    }

    @Override
    public boolean isEmpty() {
        return deque.isEmpty();
    }

    @Override
    public boolean removeAll(Collection<?> c) {
        return deque.removeAll(c);
    }

    @Override
    public boolean retainAll(Collection<?> c) {
        return deque.retainAll(c);
    }

    @Override
    public Object[] toArray() {
        return deque.toArray();
    }

    @Override
    public <E> E[] toArray(E[] a) {
        return deque.toArray(a);
    }

    @Override
    public boolean add(T e) {
        return offerLast(e);
    }

    @Override
    public boolean addAll(Collection<? extends T> c) {
        Objects.requireNonNull(c);
        boolean modified = false;
        for (T element : c) {
            if (add(element)) {
                modified = true;
            }
        }
        return modified;
    }

    @Override
    public void addFirst(T e) {
        offerFirst(e);
    }

    @Override
    public void addLast(T e) {
        offerLast(e);
    }

    @Override
    public boolean contains(Object o) {
        return deque.contains(o);
    }

    @Override
    public Iterator<T> descendingIterator() {
        return deque.descendingIterator();
    }

    @Override
    public T element() {
        return deque.element();
    }

    @Override
    public T getFirst() {
        return deque.getFirst();
    }

    @Override
    public T getLast() {
        return deque.getLast();
    }

    @Override
    public Iterator<T> iterator() {
        return deque.iterator();
    }

    @Override
    public boolean offer(T e) {
        return offerLast(e);
    }

    @Override
    public boolean offerFirst(T e) {
        Objects.requireNonNull(e);
        if (nEntry == 0) {
            return false;
        }
        while (deque.size() >= nEntry) {
            deque.removeLast();
        }
        return deque.offerFirst(e);
    }

    @Override
    public boolean offerLast(T e) {
        Objects.requireNonNull(e);
        if (nEntry == 0) {
            return false;
        }
        while (deque.size() >= nEntry) {
            deque.removeFirst();
        }
        return deque.offerLast(e);
    }

    @Override
    public T peek() {
        return deque.peek();
    }

    @Override
    public T peekFirst() {
        return deque.peekFirst();
    }

    @Override
    public T peekLast() {
        return deque.peekLast();
    }

    @Override
    public T poll() {
        return deque.poll();
    }

    @Override
    public T pollFirst() {
        return deque.pollFirst();
    }

    @Override
    public T pollLast() {
        return deque.pollLast();
    }

    @Override
    public T pop() {
        return deque.pop();
    }

    @Override
    public void push(T e) {
        addFirst(e);
    }

    @Override
    public T remove() {
        return deque.remove();
    }

    @Override
    public boolean remove(Object o) {
        return deque.remove(o);
    }

    @Override
    public T removeFirst() {
        return deque.removeFirst();
    }

    @Override
    public boolean removeFirstOccurrence(Object o) {
        return deque.removeFirstOccurrence(o);
    }

    @Override
    public T removeLast() {
        return deque.removeLast();
    }

    @Override
    public boolean removeLastOccurrence(Object o) {
        return deque.removeLastOccurrence(o);
    }

    @Override
    public int size() {
        return deque.size();
    }

    @Override
    public String toString() {
        return deque.toString();
    }
}
