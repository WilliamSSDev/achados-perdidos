package com.academic.lostandfound.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.util.Base64;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.academic.lostandfound.domain.model.ItemStatus;
import com.academic.lostandfound.domain.repository.ItemRepository;
import com.academic.lostandfound.domain.repository.LocalRepository;
import com.academic.lostandfound.domain.repository.UserRepository;
import com.academic.lostandfound.domain.user.User;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SampleDataSeederTest {
    @Autowired private UserRepository users;
    @Autowired private ItemRepository items;
    @Autowired private LocalRepository locals;
    @Autowired private PasswordEncoder encoder;

    @Test
    void seedsTheRequestedDatasetAndCanSafelyFillMissingItemsOnRerun() throws Exception {
        var seeder = new SampleDataSeeder(users, items, locals, encoder);
        seeder.run();

        assertEquals(3, users.count());
        assertEquals(6, locals.count());
        assertEquals(20, items.count());
        var seededItems = items.findAll();
        assertEquals(10, seededItems.stream().filter(item -> item.getStatus() == ItemStatus.PERDIDO).count());
        assertEquals(10, seededItems.stream().filter(item -> item.getStatus() == ItemStatus.ENCONTRADO).count());
        assertEquals(6, seededItems.stream().map(item -> item.getLocalId().getId()).distinct().count());

        for (var item : seededItems) {
            assertNotNull(item.getLocalId());
            assertNotNull(item.getUserID());
            assertTrue(item.getImageUrl().startsWith("data:image/"));
            byte[] image = Base64.getDecoder().decode(item.getImageUrl().split(",", 2)[1]);
            assertNotNull(ImageIO.read(new ByteArrayInputStream(image)), item.getTitle());
        }

        User william = (User) users.findByLogin("william@demo.invalid");
        User alan = (User) users.findByLogin("alan@demo.invalid");
        User enzo = (User) users.findByLogin("enzo@demo.invalid");
        assertEquals(7, seededItems.stream().filter(item -> item.getUserID().equals(william)).count());
        assertEquals(7, seededItems.stream().filter(item -> item.getUserID().equals(alan)).count());
        assertEquals(6, seededItems.stream().filter(item -> item.getUserID().equals(enzo)).count());
        assertTrue(encoder.matches("Demo@2026!", william.getPassword()));

        william.setPassword("existing-password-must-be-preserved");
        users.saveAndFlush(william);
        seeder.run();
        assertEquals(20, items.count());
        assertEquals("existing-password-must-be-preserved", william.getPassword());

        items.delete(seededItems.getFirst());
        items.flush();
        seeder.run();
        assertEquals(20, items.count());
        assertEquals(3, users.count());
        assertEquals(6, locals.count());
    }
}
