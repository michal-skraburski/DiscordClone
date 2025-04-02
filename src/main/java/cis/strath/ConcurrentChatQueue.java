package cis.strath;

import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicReference;

public class ConcurrentChatQueue<T> {
    private static class Node<T> {
        T value;
        AtomicReference<Node<T>> next;

        Node(T value) {
            this.value = value;
            this.next = new AtomicReference<>(null);
        }
    }

    private final AtomicReference<Node<T>> head;
    private final AtomicReference<Node<T>> tail;

    public ConcurrentChatQueue() {
        Node<T> dummy = new Node<>(null); // Dummy node to avoid null issues
        head = new AtomicReference<>(dummy);
        tail = new AtomicReference<>(dummy);
    }

    public void add(T value) {
        Node<T> newNode = new Node<>(value);
        while (true) {
            Node<T> last = tail.get();
            Node<T> next = last.next.get();
            if (last == tail.get()) { // Ensure the tail is up-to-date
                if (next == null) { // Tail is correct
                    if (last.next.compareAndSet(null, newNode)) {
                        tail.compareAndSet(last, newNode);
                        return;
                    }
                } else { // Tail is stale, move it forward
                    tail.compareAndSet(last, next);
                }
            }
        }
    }

    public T poll() {
        while (true) {
            Node<T> first = head.get();
            Node<T> last = tail.get();
            Node<T> next = first.next.get();
            if (first == head.get()) {
                if (first == last) {
                    if (next == null) {
                        return null; // Queue is empty
                    }
                    tail.compareAndSet(last, next);
                } else {
                    T value = next.value;
                    if (head.compareAndSet(first, next)) {
                        return value;
                    }
                }
            }
        }
    }

    public ArrayList<T> getChat()
    {
        ArrayList<T> chat = new ArrayList<>();
        Node<T> current = head.get();
        while (current != null)
        {
            chat.add(current.value);
            current = current.next.get();
        }

        return chat;
    }

    public int size() {
        int count = 0;
        Node<T> current = head.get().next.get(); // Skip dummy node
        while (current != null) {
            count++;
            current = current.next.get();
        }
        return count;
    }

    public boolean isEmpty() {
        return head.get().next.get() == null;
    }
}
