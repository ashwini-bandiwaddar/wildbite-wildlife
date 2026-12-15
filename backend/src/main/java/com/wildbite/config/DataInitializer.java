package com.wildbite.config;

import com.wildbite.model.Animal;
import com.wildbite.model.CafeCategory;
import com.wildbite.model.CafeMenuItem;
import com.wildbite.model.Destination;
import com.wildbite.model.Offer;
import com.wildbite.model.Role;
import com.wildbite.model.User;
import com.wildbite.repository.AnimalRepository;
import com.wildbite.repository.CafeCategoryRepository;
import com.wildbite.repository.CafeMenuItemRepository;
import com.wildbite.repository.DestinationRepository;
import com.wildbite.repository.OfferRepository;
import com.wildbite.repository.RoleRepository;
import com.wildbite.repository.UserRepository;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.Base64;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds foundational roles, destinations, animals, cafe catalog, offers, and a secure initial admin account.
 */
@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final DestinationRepository destinationRepository;
    private final AnimalRepository animalRepository;
    private final CafeCategoryRepository categoryRepository;
    private final CafeMenuItemRepository menuRepository;
    private final OfferRepository offerRepository;
    private final PasswordEncoder passwordEncoder;
    private final String configuredAdminPassword;

    public DataInitializer(
            RoleRepository roleRepository,
            UserRepository userRepository,
            DestinationRepository destinationRepository,
            AnimalRepository animalRepository,
            CafeCategoryRepository categoryRepository,
            CafeMenuItemRepository menuRepository,
            OfferRepository offerRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.bootstrap-password:}") String configuredAdminPassword
    ) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.destinationRepository = destinationRepository;
        this.animalRepository = animalRepository;
        this.categoryRepository = categoryRepository;
        this.menuRepository = menuRepository;
        this.offerRepository = offerRepository;
        this.passwordEncoder = passwordEncoder;
        this.configuredAdminPassword = configuredAdminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Role userRole = ensureRole("ROLE_USER", "Registered wildlife tourist and cafe customer");
        Role adminRole = ensureRole("ROLE_ADMIN", "WildBite sanctuary and operations administrator");

        ensureAdminAccount(adminRole);
        seedDestinationsAndAnimals();
        seedCafeCatalog();
        seedOffers();

        if (userRole == null) {
            throw new IllegalStateException("Failed to initialize ROLE_USER");
        }
    }

    private Role ensureRole(String name, String description) {
        return roleRepository.findByName(name)
                .orElseGet(() -> roleRepository.save(new Role(name, description)));
    }

    private void ensureAdminAccount(Role adminRole) {
        if (userRepository.countByRoleName("ROLE_ADMIN") > 0) {
            return;
        }
        String rawPassword = configuredAdminPassword != null ? configuredAdminPassword.trim() : "";
        boolean generated = false;
        if (rawPassword.isEmpty()) {
            byte[] bytes = new byte[12];
            new SecureRandom().nextBytes(bytes);
            rawPassword = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            generated = true;
        }

        User admin = new User();
        admin.setFullName("WildBite Sanctuary Admin");
        admin.setEmail("admin@wildbite.com");
        admin.setPhone("+91-90000-00001");
        admin.setPasswordHash(passwordEncoder.encode(rawPassword));
        admin.setRole(adminRole);
        admin.setActive(true);
        admin.setNotificationsEnabled(true);
        userRepository.save(admin);

        if (generated) {
            log.warn("=================================================================");
            log.warn("Initial Admin Account Created: email='admin@wildbite.com'");
            log.warn("Temporary Bootstrap Password: {}", rawPassword);
            log.warn("Set WILDBITE_ADMIN_PASSWORD or change this password after login.");
            log.warn("=================================================================");
        } else {
            log.info("Initial Admin Account Created: email='admin@wildbite.com' using WILDBITE_ADMIN_PASSWORD.");
        }
    }

    private void seedDestinationsAndAnimals() {
        if (destinationRepository.count() == 0) {
            Destination corbett = createDestination(
                    "Jim Corbett Tiger Reserve", "Nainital District", "Uttarakhand",
                    "India's oldest national park famous for Royal Bengal Tigers, misty riverbeds, and dense Sal forests.",
                    "Jeep Safari,Canter Safari,Bird Watching,Nature Trail",
                    "250.00", "1850.00", "November to June", "assets/images/dest-corbett.jpg", true
            );
            Destination kaziranga = createDestination(
                    "Kaziranga National Park", "Golaghat & Nagaon", "Assam",
                    "A UNESCO World Heritage Site renowned for the Great Indian One-Horned Rhinoceros and Brahmaputra floodplains.",
                    "Elephant Safari,Jeep Safari,Wetland Viewing,Photography",
                    "300.00", "2100.00", "November to April", "assets/images/dest-kaziranga.jpg", true
            );
            Destination ranthambore = createDestination(
                    "Ranthambore Wildlife Sanctuary", "Sawai Madhopur", "Rajasthan",
                    "Dramatic Aravalli hills, ancient fort ruins, and lakes teeming with tigers, leopards, and marsh crocodiles.",
                    "Jeep Safari,Fort Walk,Wildlife Photography,Lake Trail",
                    "280.00", "1950.00", "October to June", "assets/images/dest-ranthambore.svg", true
            );
            Destination kabini = createDestination(
                    "Kabini Forest Reserve", "Nagarhole Backwaters", "Karnataka",
                    "Lush southern backwaters celebrated for black panthers, Asiatic elephant herds, and tranquil boat safaris.",
                    "Boat Safari,Jeep Safari,Night Eco Walk,Birding",
                    "320.00", "2250.00", "October to May", "assets/images/dest-kabini.svg", true
            );

            List<Destination> saved = destinationRepository.saveAll(List.of(corbett, kaziranga, ranthambore, kabini));

            if (animalRepository.count() == 0) {
                animalRepository.saveAll(List.of(
                        createAnimal("Royal Bengal Tiger", "Panthera tigris tigris", "Dense Sal Forests & Grasslands",
                                "Carnivore (Deer, Wild Boar, Sambar)", "Endangered",
                                "Each tiger has a unique stripe pattern comparable to human fingerprints and can swim across wide rivers.",
                                "assets/images/animal-tiger.svg", saved.get(0), true),
                        createAnimal("One-Horned Rhinoceros", "Rhinoceros unicornis", "Alluvial Floodplains & Tall Grasses",
                                "Herbivore (Grasses, Aquatic Plants, Fruits)", "Vulnerable",
                                "Its single keratin horn grows continuously and its armor-like skin folds help regulate body temperature.",
                                "assets/images/animal-rhino.svg", saved.get(1), true),
                        createAnimal("Indian Leopard", "Panthera pardus fusca", "Rocky Hills & Dry Deciduous Forests",
                                "Carnivore (Spotted Deer, Langurs, Birds)", "Vulnerable",
                                "Exceptional climbers capable of hauling prey heavier than themselves high up into tree canopies.",
                                "assets/images/animal-leopard.svg", saved.get(2), true),
                        createAnimal("Asiatic Elephant", "Elephas maximus indicus", "Tropical Forests & River Backwaters",
                                "Herbivore (Bamboo, Bark, Wild Grasses, Bananas)", "Endangered",
                                "Elephants communicate over kilometers using low-frequency infrasound vibrations felt through their feet.",
                                "assets/images/animal-elephant.svg", saved.get(3), true)
                ));
            }
        }
    }

    private void seedCafeCatalog() {
        if (categoryRepository.count() == 0) {
            CafeCategory brews = createCategory("Forest Brews & Beverages", "Fresh estate coffee, herbal infusions, and cooling drinks", 1);
            CafeCategory snacks = createCategory("Trail Snacks & Starters", "Warm baked bites before or after your safari", 2);
            CafeCategory meals = createCategory("Eco-Lodge Meals", "Wholesome regional platters and hearty jungle bowls", 3);
            CafeCategory desserts = createCategory("Wilderness Desserts", "Handcrafted honey cakes and seasonal fruit treats", 4);
            List<CafeCategory> cats = categoryRepository.saveAll(List.of(brews, snacks, meals, desserts));

            if (menuRepository.count() == 0) {
                menuRepository.saveAll(List.of(
                        createMenuItem(cats.get(0), "Coorg Estate Filter Coffee",
                                "Single-origin dark roast brewed with steamed farm milk and jaggery option.",
                                "140.00", "assets/images/cafe-coffee.svg", true),
                        createMenuItem(cats.get(0), "Wild Mint & Lemongrass Cooler",
                                "Chilled forest botanical infusion with crushed mint, lime, and wildflower honey.",
                                "160.00", "assets/images/cafe-cooler.jpg", true),
                        createMenuItem(cats.get(1), "Smoked Herb Trail Bruschetta",
                                "Artisanal sourdough topped with roasted woodland mushrooms, garlic, and basil.",
                                "240.00", "assets/images/cafe-bruschetta.svg", true),
                        createMenuItem(cats.get(1), "Safari Paneer & Pepper Skewers",
                                "Char-grilled cottage cheese marinated in forest spices with mint chutney.",
                                "280.00", "assets/images/cafe-skewers.jpg", true),
                        createMenuItem(cats.get(2), "Ranger's Millet & Curry Bowl",
                                "Warm foxtail millet served with slow-simmered seasonal vegetables and herb broth.",
                                "340.00", "assets/images/cafe-bowl.svg", true),
                        createMenuItem(cats.get(2), "Jungle Lodge Grilled Chicken Platter",
                                "Herb-marinated chicken breast with wild rice pilaf and roasted root vegetables.",
                                "420.00", "assets/images/cafe-platter.jpg", false),
                        createMenuItem(cats.get(3), "Sundarban Honey & Almond Cake",
                                "Moist whole-wheat sponge glazed with raw mangrove honey and toasted almonds.",
                                "210.00", "assets/images/cafe-cake.svg", true)
                ));
            }
        }
    }

    private void seedOffers() {
        if (offerRepository.count() == 0) {
            offerRepository.saveAll(List.of(
                    createOffer("WILD15", "Winter Safari Explorer 15% Off",
                            "Enjoy 15% off on all morning and afternoon safari bookings this season.",
                            "15.00", "SAFARI", LocalDate.now().minusDays(7), LocalDate.now().plusMonths(6), true),
                    createOffer("CAFE10", "Trail Cafe Refreshment 10% Off",
                            "Save 10% on forest brews, trail snacks, and eco-lodge meals at WildBite Cafe.",
                            "10.00", "CAFE", LocalDate.now().minusDays(7), LocalDate.now().plusMonths(6), false),
                    createOffer("ECOWILD20", "All-Access WildBite Combo 20% Off",
                            "Seasonal 20% discount applicable across both safari bookings and cafe orders.",
                            "20.00", "ALL", LocalDate.now().minusDays(7), LocalDate.now().plusMonths(6), true)
            ));
        }
    }

    private Destination createDestination(
            String name, String location, String state, String description, String activities,
            String entryFee, String safariPrice, String bestSeason, String imageUrl, boolean featured
    ) {
        Destination d = new Destination();
        d.setName(name);
        d.setLocation(location);
        d.setState(state);
        d.setDescription(description);
        d.setActivities(activities);
        d.setEntryFee(new BigDecimal(entryFee));
        d.setSafariPricePerPerson(new BigDecimal(safariPrice));
        d.setBestSeason(bestSeason);
        d.setImageUrl(imageUrl);
        d.setFeatured(featured);
        d.setActive(true);
        return d;
    }

    private Animal createAnimal(
            String name, String species, String habitat, String foodHabits,
            String status, String facts, String imageUrl, Destination dest, boolean featured
    ) {
        Animal a = new Animal();
        a.setName(name);
        a.setSpecies(species);
        a.setHabitat(habitat);
        a.setFoodHabits(foodHabits);
        a.setConservationStatus(status);
        a.setInterestingFacts(facts);
        a.setImageUrl(imageUrl);
        a.setDestination(dest);
        a.setFeatured(featured);
        return a;
    }

    private CafeCategory createCategory(String name, String description, int order) {
        CafeCategory c = new CafeCategory();
        c.setName(name);
        c.setDescription(description);
        c.setDisplayOrder(order);
        return c;
    }

    private CafeMenuItem createMenuItem(
            CafeCategory category, String name, String description, String price, String imageUrl, boolean vegetarian
    ) {
        CafeMenuItem m = new CafeMenuItem();
        m.setCategory(category);
        m.setName(name);
        m.setDescription(description);
        m.setPrice(new BigDecimal(price));
        m.setImageUrl(imageUrl);
        m.setVegetarian(vegetarian);
        m.setAvailable(true);
        return m;
    }

    private Offer createOffer(
            String code, String title, String description, String percent,
            String scope, LocalDate from, LocalDate until, boolean seasonal
    ) {
        Offer o = new Offer();
        o.setCode(code);
        o.setTitle(title);
        o.setDescription(description);
        o.setDiscountPercent(new BigDecimal(percent));
        o.setApplicableTo(scope);
        o.setValidFrom(from);
        o.setValidUntil(until);
        o.setSeasonal(seasonal);
        o.setActive(true);
        return o;
    }
}
