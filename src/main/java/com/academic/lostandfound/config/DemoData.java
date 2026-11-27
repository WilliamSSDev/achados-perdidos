package com.academic.lostandfound.config;
import org.springframework.context.annotation.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.academic.lostandfound.domain.repository.*;
import com.academic.lostandfound.domain.model.*;
import com.academic.lostandfound.domain.user.*;
import com.academic.lostandfound.application.service.ItemCategory;
import java.time.LocalDateTime;
@Configuration @Profile("demo")
public class DemoData {
    @Bean CommandLineRunner seed(UserRepository users, ItemRepository items, LocalRepository locals, PasswordEncoder encoder) { return args -> {
        String[] names={"William Sampaio Souza","Alan Gonzaga Teles","Enzo Rifonas"};
        String[] emails={"william@demo.invalid","alan@demo.invalid","enzo@demo.invalid"};
        for(int i=0;i<names.length;i++) {
            if(users.existsByEmail(emails[i])) continue;
            User u=new User(); u.setName(names[i]);u.setEmail(emails[i]);u.setLogin(emails[i]);u.setPassword(encoder.encode("Demo@2026!"));u.setPhoneString("1190000000"+i);u.setCity("São Paulo, SP");u.setRole(UserRole.USER);users.save(u);
            LocalEntity local=locals.findByNameIgnoreCase("Biblioteca do campus").orElseGet(()->{LocalEntity l=new LocalEntity();l.setName("Biblioteca do campus");l.setAddress("Campus — ambiente de demonstração");l.setLatitude(0.0);l.setLongitude(0.0);return locals.save(l);});
            String[] titles={"Carteira marrom de couro","Chaves com chaveiro azul","Mochila preta"};
            ItemStatus[] statuses={ItemStatus.PERDIDO,ItemStatus.ENCONTRADO,ItemStatus.RECUPERADO};
            Item item=new Item(titles[i],"Item fictício para demonstração acadêmica. Não contém dados pessoais reais.",ItemCategory.ACCESSORIES,statuses[i],LocalDateTime.now(),local.getName(),null,u,local); items.save(item);
        }
    }; }
}
