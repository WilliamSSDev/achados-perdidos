package com.academic.lostandfound.config;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.academic.lostandfound.application.service.ItemCategory;
import com.academic.lostandfound.domain.model.City;
import com.academic.lostandfound.domain.model.Item;
import com.academic.lostandfound.domain.model.ItemStatus;
import com.academic.lostandfound.domain.model.LocalEntity;
import com.academic.lostandfound.domain.repository.ItemRepository;
import com.academic.lostandfound.domain.repository.LocalRepository;
import com.academic.lostandfound.domain.repository.UserRepository;
import com.academic.lostandfound.domain.user.User;
import com.academic.lostandfound.domain.user.UserRole;

@Component
@Profile({"demo", "seed-data", "cloud-demo"})
public class SampleDataSeeder implements CommandLineRunner {
    private static final String SAMPLE_PASSWORD = "Demo@2026!";

    private final UserRepository users;
    private final ItemRepository items;
    private final LocalRepository locals;
    private final PasswordEncoder passwordEncoder;

    public SampleDataSeeder(UserRepository users, ItemRepository items, LocalRepository locals,
            PasswordEncoder passwordEncoder) {
        this.users = users;
        this.items = items;
        this.locals = locals;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) throws IOException {
        List<User> owners = List.of(
                ensureUser("William Sampaio Souza", "william@demo.invalid", "11900000000"),
                ensureUser("Alan Gonzaga Teles", "alan@demo.invalid", "11900000001"),
                ensureUser("Enzo Rifonas", "enzo@demo.invalid", "11900000002"));

        List<LocalEntity> locations = List.of(
                ensureLocal("Biblioteca do campus", "Biblioteca", "Campus demonstrativo, bloco da biblioteca"),
                ensureLocal("Cantina central", "Cantina", "Campus demonstrativo, pátio central"),
                ensureLocal("Bloco A", "Salas de aula", "Campus demonstrativo, corredor do bloco A"),
                ensureLocal("Laboratório de informática", "Laboratório", "Campus demonstrativo, bloco de tecnologia"),
                ensureLocal("Quadra esportiva", "Esportes", "Campus demonstrativo, centro esportivo"),
                ensureLocal("Estacionamento principal", "Estacionamento", "Campus demonstrativo, entrada principal"));

        List<SampleItem> samples = sampleItems();
        LocalDateTime now = LocalDateTime.now();
        int createdItems = 0;
        for (int index = 0; index < samples.size(); index++) {
            SampleItem sample = samples.get(index);
            User owner = owners.get(index % owners.size());
            LocalEntity location = locations.get(index % locations.size());
            if (items.existsByUserIdAndTitle(owner, sample.title())) {
                continue;
            }

            ItemStatus status = index % 2 == 0 ? ItemStatus.PERDIDO : ItemStatus.ENCONTRADO;
            var item = new Item(sample.title(), sample.description() + " Foto ilustrativa; anúncio de demonstração.",
                    sample.category(), status, now.minusHours(index * 5L), location.getName(),
                    loadImage(sample.imageFile()), owner, location);
            items.save(item);
            createdItems++;
        }

        System.out.printf("Sample data: %d users, %d locations, %d sample items (%d newly created).%n",
                owners.size(), locations.size(), samples.size(), createdItems);
    }

    private User ensureUser(String name, String email, String phone) {
        var existing = users.findByLogin(email);
        if (existing instanceof User user) {
            return user;
        }

        var user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setLogin(email);
        user.setPassword(passwordEncoder.encode(SAMPLE_PASSWORD));
        user.setPhoneString(phone);
        user.setCity(City.SAO_PAULO);
        user.setRole(UserRole.USER);
        return users.save(user);
    }

    private LocalEntity ensureLocal(String name, String type, String address) {
        return locals.findByNameIgnoreCase(name).orElseGet(() -> {
            var location = new LocalEntity();
            location.setName(name);
            location.setType(type);
            location.setAddress(address);
            location.setDescription("Local fictício para demonstração de achados e perdidos.");
            location.setLatitude(0.0);
            location.setLongitude(0.0);
            return locals.save(location);
        });
    }

    private String loadImage(String filename) throws IOException {
        var resource = new ClassPathResource("seed-data/images/" + filename);
        try (var input = resource.getInputStream()) {
            String mimeType = filename.endsWith(".png") ? "image/png" : "image/jpeg";
            return "data:" + mimeType + ";base64," + Base64.getEncoder().encodeToString(input.readAllBytes());
        }
    }

    // The seed-data profile is a one-time command. Commit the seed before shutting down.
    @EventListener(ApplicationReadyEvent.class)
    public void closeAfterOneTimeSeed(ApplicationReadyEvent event) {
        if (event.getApplicationContext().getEnvironment().matchesProfiles("seed-data")) {
            System.out.println("Sample data committed. Closing the one-time seed application.");
            event.getApplicationContext().close();
        }
    }

    private List<SampleItem> sampleItems() {
        return List.of(
                new SampleItem("Carteira marrom de couro", "Carteira de couro marrom, com compartimentos para cartões.", ItemCategory.ACCESSORIES, "wallet.png"),
                new SampleItem("Chaves com chaveiro metálico", "Molho com três chaves e uma argola metálica.", ItemCategory.KEYS, "keys.jpg"),
                new SampleItem("Mochila preta", "Mochila preta com bolso frontal e alças ajustáveis.", ItemCategory.BAGS, "backpack.png"),
                new SampleItem("Fone de ouvido preto", "Fone de ouvido preto com arco e almofadas grandes.", ItemCategory.ELECTRONICS, "headphones.jpg"),
                new SampleItem("Garrafa de água transparente", "Garrafa plástica transparente com tampa de rosca.", ItemCategory.OTHER, "bottle.jpg"),
                new SampleItem("Guarda-chuva", "Guarda-chuva de tamanho adulto, deixado próximo à entrada.", ItemCategory.ACCESSORIES, "umbrella.jpg"),
                new SampleItem("Óculos de armação preta", "Óculos de grau com armação retangular preta.", ItemCategory.ACCESSORIES, "glasses.png"),
                new SampleItem("Carregador de celular", "Carregador de tomada para celular, em bom estado.", ItemCategory.ELECTRONICS, "charger.jpg"),
                new SampleItem("Boné preto", "Boné preto de tecido, com ajuste na parte de trás.", ItemCategory.CLOTHES, "cap.jpg"),
                new SampleItem("Pendrive preto", "Pendrive preto com conector USB retrátil.", ItemCategory.ELECTRONICS, "usb-drive.jpg"),
                new SampleItem("Carteira marrom perdida na quadra", "Carteira marrom perdida perto da arquibancada da quadra esportiva.", ItemCategory.ACCESSORIES, "wallet.png"),
                new SampleItem("Chaves esquecidas no estacionamento", "Conjunto de chaves metálicas em uma argola simples.", ItemCategory.KEYS, "keys.jpg"),
                new SampleItem("Mochila esquecida na biblioteca", "Mochila preta com zíper frontal, deixada ao lado das mesas de estudo.", ItemCategory.BAGS, "backpack.png"),
                new SampleItem("Fone de ouvido na cantina", "Fone preto encontrado próximo ao balcão da cantina.", ItemCategory.ELECTRONICS, "headphones.jpg"),
                new SampleItem("Garrafa esquecida no bloco A", "Garrafa transparente deixada após a aula no corredor.", ItemCategory.OTHER, "bottle.jpg"),
                new SampleItem("Guarda-chuva no laboratório", "Guarda-chuva esquecido junto à porta do laboratório de informática.", ItemCategory.ACCESSORIES, "umbrella.jpg"),
                new SampleItem("Óculos perdidos na quadra", "Óculos de armação preta que desapareceram durante uma atividade esportiva.", ItemCategory.ACCESSORIES, "glasses.png"),
                new SampleItem("Carregador no estacionamento", "Carregador encontrado próximo à entrada do estacionamento.", ItemCategory.ELECTRONICS, "charger.jpg"),
                new SampleItem("Boné perdido na biblioteca", "Boné preto esquecido perto dos armários da biblioteca.", ItemCategory.CLOTHES, "cap.jpg"),
                new SampleItem("Pendrive encontrado na cantina", "Pendrive preto encontrado em uma mesa; confirmar o conteúdo para retirada.", ItemCategory.ELECTRONICS, "usb-drive.jpg"));
    }

    private record SampleItem(String title, String description, ItemCategory category, String imageFile) {}
}
