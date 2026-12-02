
package ma.affilatelink.profil.entities;

import ma.affilatelink.profil.api.Role;
import ma.affilatelink.common.exceptions.InvalidProfileStatusException;
import ma.affilatelink.profil.enums.Niche;
import ma.affilatelink.profil.enums.ProfileStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProfileEntityTest {

    @Test
    void publisherShouldStartWithPendingStatus() {
        Publisher publisher = new Publisher(
                "Mohamed",
                "El Masghati",
                Niche.BEAUTY,
                "Content creator",
                "Morocco",
                "publisher@test.com",
                "$2a$10$testHashForUnitTestsOnly000000000000000000000000000000"
        );

        assertEquals(ProfileStatus.PENDING, publisher.getStatus());
        assertEquals("publisher@test.com", publisher.getEmail());
        assertNotNull(publisher.getCreatedAt());
    }

    @Test
    void advertiserShouldStartWithPendingStatus() {
        Advertiser advertiser = new Advertiser(
                "AffiliateLink",
                "Technology",
                "https://example.com",
                "advertiser@test.com",
                "$2a$10$testHashForUnitTestsOnly000000000000000000000000000000"
        );

        assertEquals(ProfileStatus.PENDING, advertiser.getStatus());
        assertEquals("advertiser@test.com", advertiser.getEmail());
        assertNotNull(advertiser.getCreatedAt());
    }

    @Test
    void pendingProfileShouldBeActivated() {
        Publisher publisher = createPublisher();

        publisher.activate();

        assertEquals(ProfileStatus.ACTIVE, publisher.getStatus());
    }

    @Test
    void activeProfileShouldBeSuspended() {
        Publisher publisher = createPublisher();
        publisher.activate();

        publisher.suspend();

        assertEquals(ProfileStatus.SUSPENDED, publisher.getStatus());
    }

    @Test
    void suspendedProfileShouldBeReactivated() {
        Publisher publisher = createPublisher();
        publisher.activate();
        publisher.suspend();

        publisher.activate();

        assertEquals(ProfileStatus.ACTIVE, publisher.getStatus());
    }

    @Test
    void activeProfileShouldNotBeActivatedAgain() {
        Publisher publisher = createPublisher();
        publisher.activate();

        assertThrows(
                InvalidProfileStatusException.class,
                publisher::activate
        );
    }

    @Test
    void pendingProfileShouldNotBeSuspended() {
        Publisher publisher = createPublisher();

        assertThrows(
                InvalidProfileStatusException.class,
                publisher::suspend
        );
    }

    @Test
    void suspendedProfileShouldNotBeSuspendedAgain() {
        Publisher publisher = createPublisher();
        publisher.activate();
        publisher.suspend();

        assertThrows(
                InvalidProfileStatusException.class,
                publisher::suspend
        );
    }

    @Test
    void eachSubtypeShouldFixItsRole() {
        Advertiser advertiser = new Advertiser(
                "AffiliateLink",
                "Technology",
                "https://example.com",
                "advertiser@test.com",
                "hash"
        );

        assertEquals(Role.PUBLISHER, createPublisher().getRole());
        assertEquals(Role.ADVERTISER, advertiser.getRole());
        assertEquals(Role.ADMIN, new Admin("admin@test.com", "hash").getRole());
    }

    @Test
    void adminShouldStartActive() {
        Admin admin = new Admin("admin@test.com", "hash");

        assertEquals(ProfileStatus.ACTIVE, admin.getStatus());
        assertTrue(admin.isActive());
    }

    @Test
    void newProfileShouldStartWithTokenVersionZero() {
        assertEquals(0, createPublisher().getTokenVersion());
    }

    @Test
    void suspensionShouldIncrementTokenVersion() {
        Publisher publisher = createPublisher();
        publisher.activate();

        publisher.suspend();

        assertEquals(1, publisher.getTokenVersion());
        assertFalse(publisher.isActive());
    }

    @Test
    void reactivationShouldNotRestoreTokenVersion() {
        Publisher publisher = createPublisher();
        publisher.activate();
        publisher.suspend();

        publisher.activate();

        assertEquals(1, publisher.getTokenVersion());
        assertTrue(publisher.isActive());
    }

    @Test
    void adminCannotBeSuspended() {
        Admin admin = new Admin("admin@test.com", "hash");

        assertThrows(InvalidProfileStatusException.class, admin::suspend);
        assertEquals(ProfileStatus.ACTIVE, admin.getStatus());
        assertEquals(0, admin.getTokenVersion());
    }
    private Publisher createPublisher() {
        return new Publisher(
                "Mohamed",
                "El Masghati",
                Niche.BEAUTY,
                "Content creator",
                "Morocco",
                "publisher@test.com",
                "$2a$10$testHashForUnitTestsOnly000000000000000000000000000000"
        );
    }
}
