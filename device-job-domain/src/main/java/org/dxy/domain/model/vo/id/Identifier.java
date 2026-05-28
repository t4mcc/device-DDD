package org.dxy.domain.model.vo.id;

import com.fasterxml.jackson.annotation.JsonValue;

import java.io.Serializable;
import java.util.Objects;

public abstract class Identifier<T> implements Serializable {

    protected final T value;

    protected Identifier(T value) {
        if (value == null) {
            throw new IllegalArgumentException("id value cannot be null");
        }
        this.value = value;
    }

    @JsonValue
    public T getValue() {
        return value;
    }

    public T value() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Identifier<?> that = (Identifier<?>) o;
        return value.equals(that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}

