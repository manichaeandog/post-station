package domain.mediator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import acquaintance.IAEntity;
import org.junit.jupiter.api.Test;

class MIdentityMapTest {
    @Test
    void returnsTheSameInstanceForAKindAndId() {
        MIdentityMap map = new MIdentityMap();
        FakeEntity parcel = new FakeEntity("parcel", 7L);

        map.put(parcel);

        assertSame(parcel, map.get("parcel", 7L));
        assertTrue(map.contains("parcel", 7L));
        assertEquals(1, map.size());
    }

    @Test
    void puttingTheSameInstanceAgainIsHarmless() {
        MIdentityMap map = new MIdentityMap();
        FakeEntity parcel = new FakeEntity("parcel", 7L);

        map.put(parcel);
        map.put(parcel);

        assertEquals(1, map.size());
        assertSame(parcel, map.get("parcel", 7L));
    }

    @Test
    void rejectsASecondInstanceWithTheSameKey() {
        MIdentityMap map = new MIdentityMap();
        map.put(new FakeEntity("parcel", 7L));

        assertThrows(IllegalStateException.class, () -> map.put(new FakeEntity("parcel", 7L)));
    }

    @Test
    void keepsDifferentKindsThatShareANumericId() {
        MIdentityMap map = new MIdentityMap();
        FakeEntity parcel = new FakeEntity("parcel", 3L);
        FakeEntity shelf = new FakeEntity("shelf", 3L);

        map.put(parcel);
        map.put(shelf);

        assertSame(parcel, map.get("parcel", 3L));
        assertSame(shelf, map.get("shelf", 3L));
        assertEquals(2, map.size());
    }

    @Test
    void rejectsAnEntityWithoutAnId() {
        MIdentityMap map = new MIdentityMap();

        assertThrows(IllegalArgumentException.class, () -> map.put(new FakeEntity("parcel", null)));
    }

    @Test
    void removeAndClearDropInstances() {
        MIdentityMap map = new MIdentityMap();
        map.put(new FakeEntity("parcel", 1L));
        map.put(new FakeEntity("shelf", 1L));

        map.remove("parcel", 1L);

        assertNull(map.get("parcel", 1L));
        assertFalse(map.contains("parcel", 1L));
        assertEquals(1, map.size());

        map.clear();
        assertEquals(0, map.size());
    }

    private static final class FakeEntity implements IAEntity {
        private final String kind;
        private Long id;

        private FakeEntity(String kind, Long id) {
            this.kind = kind;
            this.id = id;
        }

        @Override
        public Long getId() {
            return id;
        }

        @Override
        public void setId(Long id) {
            this.id = id;
        }

        @Override
        public String entityKind() {
            return kind;
        }
    }
}
