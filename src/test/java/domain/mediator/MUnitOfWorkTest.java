package domain.mediator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import acquaintance.IAEntity;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class MUnitOfWorkTest {
    @Test
    void commitWritesInsertsThenUpdatesThenDeletes() {
        RecordingGateway gateway = new RecordingGateway();
        MUnitOfWork unit = new MUnitOfWork(gateway);
        FakeEntity created = new FakeEntity("parcel");
        FakeEntity dirty = new FakeEntity("parcel");
        dirty.setId(4L);
        FakeEntity removed = new FakeEntity("shelf");
        removed.setId(9L);

        unit.registerNew(created);
        unit.registerDirty(dirty);
        unit.registerRemoved(removed);
        unit.commit();

        assertEquals(List.of("insert", "update", "delete"), gateway.calls);
        assertFalse(unit.hasChanges());
    }

    @Test
    void aSecondCommitDoesNotWriteAgain() {
        RecordingGateway gateway = new RecordingGateway();
        MUnitOfWork unit = new MUnitOfWork(gateway);
        unit.registerNew(new FakeEntity("parcel"));

        unit.commit();
        unit.commit();

        assertEquals(List.of("insert"), gateway.calls);
    }

    @Test
    void registeringNewTwiceInsertsOnce() {
        RecordingGateway gateway = new RecordingGateway();
        MUnitOfWork unit = new MUnitOfWork(gateway);
        FakeEntity created = new FakeEntity("parcel");

        unit.registerNew(created);
        unit.registerNew(created);
        unit.commit();

        assertEquals(List.of("insert"), gateway.calls);
    }

    @Test
    void dirtyNewObjectStaysAnInsert() {
        RecordingGateway gateway = new RecordingGateway();
        MUnitOfWork unit = new MUnitOfWork(gateway);
        FakeEntity created = new FakeEntity("parcel");

        unit.registerNew(created);
        unit.registerDirty(created);
        unit.commit();

        assertEquals(List.of("insert"), gateway.calls);
    }

    @Test
    void removingANewObjectCancelsIt() {
        RecordingGateway gateway = new RecordingGateway();
        MUnitOfWork unit = new MUnitOfWork(gateway);
        FakeEntity created = new FakeEntity("parcel");

        unit.registerNew(created);
        unit.registerRemoved(created);

        assertFalse(unit.hasChanges());
        unit.commit();
        assertTrue(gateway.calls.isEmpty());
    }

    @Test
    void removingADirtyObjectDeletesWithoutUpdating() {
        RecordingGateway gateway = new RecordingGateway();
        MUnitOfWork unit = new MUnitOfWork(gateway);
        FakeEntity entity = new FakeEntity("parcel");
        entity.setId(2L);

        unit.registerDirty(entity);
        unit.registerRemoved(entity);
        unit.commit();

        assertEquals(List.of("delete"), gateway.calls);
    }

    @Test
    void dirtyAfterRemovedStaysDeleted() {
        RecordingGateway gateway = new RecordingGateway();
        MUnitOfWork unit = new MUnitOfWork(gateway);
        FakeEntity entity = new FakeEntity("parcel");
        entity.setId(2L);

        unit.registerRemoved(entity);
        unit.registerDirty(entity);
        unit.commit();

        assertEquals(List.of("delete"), gateway.calls);
    }

    @Test
    void rollbackDiscardsRegistrations() {
        RecordingGateway gateway = new RecordingGateway();
        MUnitOfWork unit = new MUnitOfWork(gateway);
        unit.registerNew(new FakeEntity("parcel"));

        unit.rollback();
        unit.commit();

        assertTrue(gateway.calls.isEmpty());
        assertFalse(unit.hasChanges());
    }

    @Test
    void failedInsertKeepsTheRegistration() {
        RecordingGateway gateway = new RecordingGateway();
        gateway.failOnInsert = true;
        MUnitOfWork unit = new MUnitOfWork(gateway);
        unit.registerNew(new FakeEntity("parcel"));

        assertThrows(IllegalStateException.class, unit::commit);
        assertTrue(unit.hasChanges());
    }

    @Test
    void rejectsNewWhenTheIdIsAlreadyAssigned() {
        MUnitOfWork unit = new MUnitOfWork(new RecordingGateway());
        FakeEntity entity = new FakeEntity("parcel");
        entity.setId(1L);

        assertThrows(IllegalStateException.class, () -> unit.registerNew(entity));
    }

    @Test
    void rejectsDirtyWhenTheIdIsMissing() {
        MUnitOfWork unit = new MUnitOfWork(new RecordingGateway());

        assertThrows(IllegalStateException.class, () -> unit.registerDirty(new FakeEntity("parcel")));
    }

    private static final class RecordingGateway implements MWriteGateway {
        private final List<String> calls = new ArrayList<String>();
        private boolean failOnInsert;

        @Override
        public void insert(IAEntity entity) {
            if (failOnInsert) {
                throw new IllegalStateException("insert failed");
            }
            calls.add("insert");
        }

        @Override
        public void update(IAEntity entity) {
            calls.add("update");
        }

        @Override
        public void delete(IAEntity entity) {
            calls.add("delete");
        }
    }

    private static final class FakeEntity implements IAEntity {
        private final String kind;
        private Long id;

        private FakeEntity(String kind) {
            this.kind = kind;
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
