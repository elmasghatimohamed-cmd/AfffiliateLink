package ma.affilatelink.profil.config;

import ma.affilatelink.profil.api.Role;
import ma.affilatelink.profil.entities.Admin;
import ma.affilatelink.profil.entities.Publisher;
import ma.affilatelink.profil.enums.Niche;
import ma.affilatelink.profil.repositories.AdminRepository;
import ma.affilatelink.profil.repositories.ProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminAccountInitializerTest {

    private ProfileRepository profileRepository;
    private AdminRepository adminRepository;
    private PasswordEncoder passwordEncoder;
    private AdminAccountInitializer initializer;

    @BeforeEach
    void setUp() {
        profileRepository = mock(ProfileRepository.class);
        adminRepository = mock(AdminRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        when(passwordEncoder.encode("Admin1234!")).thenReturn("encoded");
        when(adminRepository.save(any(Admin.class))).thenAnswer(inv -> inv.getArgument(0));

        initializer = new AdminAccountInitializer(
                new AdminProperties("  Admin@Test.Local ", "Admin1234!"),
                profileRepository, adminRepository, passwordEncoder);
    }

    @Test
    void createsActiveAdminWithNormalizedEmailAndHashedPassword() {
        when(profileRepository.findByEmailIgnoreCase("admin@test.local")).thenReturn(Optional.empty());

        initializer.run(null);

        ArgumentCaptor<Admin> captor = ArgumentCaptor.forClass(Admin.class);
        verify(adminRepository).save(captor.capture());
        Admin admin = captor.getValue();
        assertEquals("admin@test.local", admin.getEmail());
        assertEquals("encoded", admin.getPasswordHash());
        assertEquals(Role.ADMIN, admin.getRole());
        assertTrue(admin.isActive());
    }

    @Test
    void doesNothingWhenAdminAlreadyExists() {
        when(profileRepository.findByEmailIgnoreCase("admin@test.local"))
                .thenReturn(Optional.of(new Admin("admin@test.local", "hash")));

        initializer.run(null);

        verify(adminRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void refusesToStartWhenEmailBelongsToAnotherProfile() {
        when(profileRepository.findByEmailIgnoreCase("admin@test.local")).thenReturn(Optional.of(
                new Publisher("Ali", "Test", Niche.TECH, "Bio", "Morocco", "admin@test.local", "hash")));

        assertThrows(IllegalStateException.class, () -> initializer.run(null));
        verify(adminRepository, never()).save(any());
    }

    @Test
    void rejectsInvalidAdminProperties() {
        assertThrows(IllegalStateException.class, () -> new AdminProperties(" ", "Admin1234!"));
        assertThrows(IllegalStateException.class, () -> new AdminProperties("a@b.c", "short"));
        assertThrows(IllegalStateException.class, () -> new AdminProperties("a@b.c", "WayTooLongPassword1"));
    }
}