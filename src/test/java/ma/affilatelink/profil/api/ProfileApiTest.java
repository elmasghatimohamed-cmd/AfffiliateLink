package ma.affilatelink.profil.api;

import ma.affilatelink.profil.entities.Publisher;
import ma.affilatelink.profil.enums.Niche;
import ma.affilatelink.profil.repositories.AdvertiserRepository;
import ma.affilatelink.profil.repositories.ProfileRepository;
import ma.affilatelink.profil.repositories.PublisherRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProfileApiTest {

    private ProfileRepository profileRepository;
    private ProfileApi profileApi;

    @BeforeEach
    void setUp() {
        profileRepository = mock(ProfileRepository.class);
        profileApi = new ProfileApi(mock(AdvertiserRepository.class), profileRepository,
                mock(PublisherRepository.class));
    }

    @Test
    void findCredentialsMapsTheProfile() {
        Publisher publisher = new Publisher("Ali", "Test", Niche.TECH, "Bio", "Morocco", "pub@test.com", "hash");
        publisher.activate();
        when(profileRepository.findByEmailIgnoreCase("pub@test.com")).thenReturn(Optional.of(publisher));

        ProfileCredentials credentials = profileApi.findCredentials("  pub@test.com ").orElseThrow();

        assertEquals("pub@test.com", credentials.email());
        assertEquals("hash", credentials.passwordHash());
        assertEquals(Role.PUBLISHER, credentials.role());
        assertTrue(credentials.active());
        assertEquals(0, credentials.tokenVersion());
    }

    @Test
    void findCredentialsIsEmptyForUnknownOrBlankEmail() {
        when(profileRepository.findByEmailIgnoreCase("unknown@test.com")).thenReturn(Optional.empty());

        assertTrue(profileApi.findCredentials("unknown@test.com").isEmpty());
        assertTrue(profileApi.findCredentials("  ").isEmpty());
        assertTrue(profileApi.findCredentials(null).isEmpty());
    }

    @Test
    void findCredentialsByIdMapsTheProfile() {
        Publisher publisher = new Publisher("Ali", "Test", Niche.TECH, "Bio", "Morocco", "pub@test.com", "hash");
        when(profileRepository.findById(7L)).thenReturn(Optional.of(publisher));
        when(profileRepository.findById(99L)).thenReturn(Optional.empty());

        assertEquals(Role.PUBLISHER, profileApi.findCredentialsById(7L).orElseThrow().role());
        assertFalse(profileApi.findCredentialsById(7L).orElseThrow().active());
        assertTrue(profileApi.findCredentialsById(99L).isEmpty());
    }
}
