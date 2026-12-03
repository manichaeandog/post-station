package domain.mediator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import acquaintance.IAAuditLog;
import acquaintance.IAConstants;
import acquaintance.IADailyStats;
import acquaintance.IADatabaseStatus;
import acquaintance.IAEntity;
import acquaintance.IAExceptionRecord;
import acquaintance.IANotice;
import acquaintance.IAParcel;
import acquaintance.IAPickupRecord;
import acquaintance.IAProxyRequest;
import acquaintance.IAShelf;
import acquaintance.IAStaff;
import acquaintance.IAStudent;
import foundation.FDbConfig;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MMediatorTest {
    @Test
    void createReturnsInterfaceInstancesWithMatchingKinds() {
        MMediator mediator = new MMediator();

        assertEquals(IAConstants.KIND_STUDENT, mediator.create(IAStudent.class).entityKind());
        assertEquals(IAConstants.KIND_STAFF, mediator.create(IAStaff.class).entityKind());
        assertEquals(IAConstants.KIND_SHELF, mediator.create(IAShelf.class).entityKind());
        assertEquals(IAConstants.KIND_PARCEL, mediator.create(IAParcel.class).entityKind());
        assertEquals(IAConstants.KIND_PICKUP_RECORD, mediator.create(IAPickupRecord.class).entityKind());
        assertEquals(IAConstants.KIND_PROXY_REQUEST, mediator.create(IAProxyRequest.class).entityKind());
        assertEquals(IAConstants.KIND_EXCEPTION_RECORD, mediator.create(IAExceptionRecord.class).entityKind());
        assertEquals(IAConstants.KIND_NOTICE, mediator.create(IANotice.class).entityKind());
        assertEquals(IAConstants.KIND_AUDIT_LOG, mediator.create(IAAuditLog.class).entityKind());
        assertEquals(IAConstants.KIND_DAILY_STATS, mediator.create(IADailyStats.class).entityKind());
    }

    @Test
    void findReturnsTheIdentityMapInstanceWithoutOpeningADatabase() {
        MMediator mediator = new MMediator();
        IAParcel parcel = mediator.create(IAParcel.class);
        parcel.setId(15L);
        mediator.identityMap().put(parcel);

        assertSame(parcel, mediator.find(IAParcel.class, 15L));
    }

    @Test
    void placeholderCredentialsDoNotAttemptAConnection(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("database.properties");
        Files.writeString(file, String.join("\n", List.of(
                "db.host=unreachable.invalid",
                "db.port=1",
                "db.name=campus_parcel",
                "db.user=CHANGE_ME",
                "db.password=CHANGE_ME")));

        IADatabaseStatus status = new MMediator().checkDatabase(FDbConfig.load(file));

        assertFalse(status.ready());
        assertTrue(status.message().contains("尚未配置"));
        assertFalse(status.message().contains("无法连接"));
    }
}
