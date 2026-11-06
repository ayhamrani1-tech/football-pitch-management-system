package com.fpms.config;

import com.fpms.domain.BlockType;
import com.fpms.domain.BlockedTime;
import com.fpms.domain.Booking;
import com.fpms.domain.BookingStatus;
import com.fpms.domain.CustomerProfile;
import com.fpms.domain.Facility;
import com.fpms.domain.Notification;
import com.fpms.domain.NotificationType;
import com.fpms.domain.Payment;
import com.fpms.domain.PaymentMethod;
import com.fpms.domain.PaymentStatus;
import com.fpms.domain.Permission;
import com.fpms.domain.Pitch;
import com.fpms.domain.PitchImage;
import com.fpms.domain.PitchSize;
import com.fpms.domain.PricingRule;
import com.fpms.domain.PricingRuleType;
import com.fpms.domain.Role;
import com.fpms.domain.SurfaceType;
import com.fpms.domain.User;
import com.fpms.repository.BlockedTimeRepository;
import com.fpms.repository.BookingRepository;
import com.fpms.repository.CustomerProfileRepository;
import com.fpms.repository.NotificationRepository;
import com.fpms.repository.PaymentRepository;
import com.fpms.repository.PitchRepository;
import com.fpms.repository.PricingRuleRepository;
import com.fpms.repository.UserRepository;
import com.fpms.service.AvailabilityService;
import com.fpms.service.PricingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Loads realistic demonstration data into an empty database: staff and customer accounts,
 * pitches with images and facilities, pricing rules, a month of booking history with payments,
 * upcoming reservations, a maintenance period and notifications.
 */
@Slf4j
@Component
public class DemoDataSeeder implements ApplicationRunner {

    public static final String ADMIN_EMAIL = "admin@fpms.local";
    public static final String ADMIN_PASSWORD = "Admin@123";
    public static final String STAFF_EMAIL = "staff@fpms.local";
    public static final String STAFF_PASSWORD = "Staff@123";
    public static final String RECEPTION_EMAIL = "reception@fpms.local";
    public static final String RECEPTION_PASSWORD = "Reception@123";
    public static final String CUSTOMER_EMAIL = "ahmad@example.com";
    public static final String CUSTOMER_PASSWORD = "Customer@123";

    private static final String REF_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final DateTimeFormatter REF_DATE = DateTimeFormatter.ofPattern("yyMMdd");

    private final AppProperties props;
    private final UserRepository userRepository;
    private final CustomerProfileRepository profileRepository;
    private final PitchRepository pitchRepository;
    private final PricingRuleRepository pricingRuleRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final BlockedTimeRepository blockedTimeRepository;
    private final NotificationRepository notificationRepository;
    private final AvailabilityService availabilityService;
    private final PricingService pricingService;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate tx;
    private final Clock clock;

    public DemoDataSeeder(AppProperties props, UserRepository userRepository, CustomerProfileRepository profileRepository,
                          PitchRepository pitchRepository, PricingRuleRepository pricingRuleRepository,
                          BookingRepository bookingRepository, PaymentRepository paymentRepository,
                          BlockedTimeRepository blockedTimeRepository, NotificationRepository notificationRepository,
                          AvailabilityService availabilityService, PricingService pricingService,
                          PasswordEncoder passwordEncoder, PlatformTransactionManager txManager, Clock clock) {
        this.props = props;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.pitchRepository = pitchRepository;
        this.pricingRuleRepository = pricingRuleRepository;
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.blockedTimeRepository = blockedTimeRepository;
        this.notificationRepository = notificationRepository;
        this.availabilityService = availabilityService;
        this.pricingService = pricingService;
        this.passwordEncoder = passwordEncoder;
        this.tx = new TransactionTemplate(txManager);
        this.clock = clock;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (props.seed() == null || !props.seed().demoData()) {
            return;
        }
        if (userRepository.count() > 0) {
            log.info("Database already contains data - demo seeding skipped");
            return;
        }
        seed();
    }

    public void seed() {
        boolean withBookings = props.seed() == null || props.seed().bookingsEnabled();
        tx.executeWithoutResult(status -> doSeed(withBookings));
        log.info("Demo data loaded (bookings: {})", withBookings);
    }

    private void doSeed(boolean withBookings) {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate today = now.toLocalDate();

        User admin = user(ADMIN_EMAIL, ADMIN_PASSWORD, "Yazan Haddad", "+962790000001", Role.ADMIN, "Facility Manager", now);
        user(STAFF_EMAIL, STAFF_PASSWORD, "Rami Khalil", "+962790000002", Role.EMPLOYEE, "Duty Supervisor", now,
                Permission.VIEW_BOOKINGS, Permission.MANAGE_BOOKINGS, Permission.CONFIRM_PAYMENTS,
                Permission.VIEW_SCHEDULE, Permission.MANAGE_SCHEDULE, Permission.VIEW_CUSTOMERS);
        user(RECEPTION_EMAIL, RECEPTION_PASSWORD, "Dana Saleh", "+962790000003", Role.EMPLOYEE, "Receptionist", now,
                Permission.VIEW_BOOKINGS, Permission.VIEW_SCHEDULE, Permission.CONFIRM_PAYMENTS);

        List<User> customers = new ArrayList<>();
        customers.add(customer(CUSTOMER_EMAIL, "Ahmad Nasser", "+962791110001", "Amman", "Midfielder", now.minusDays(60)));
        customers.add(customer("lina@example.com", "Lina Mansour", "+962791110002", "Amman", "Goalkeeper", now.minusDays(55)));
        customers.add(customer("omar@example.com", "Omar Barakat", "+962791110003", "Zarqa", "Striker", now.minusDays(48)));
        customers.add(customer("sara@example.com", "Sara Odeh", "+962791110004", "Irbid", "Defender", now.minusDays(40)));
        customers.add(customer("yousef@example.com", "Yousef Hamdan", "+962791110005", "Amman", "Winger", now.minusDays(33)));
        customers.add(customer("maya@example.com", "Maya Qasem", "+962791110006", "Salt", "Midfielder", now.minusDays(25)));
        customers.add(customer("khaled@example.com", "Khaled Awad", "+962791110007", "Amman", "Striker", now.minusDays(18)));
        customers.add(customer("noor@example.com", "Noor Jaber", "+962791110008", "Madaba", "Defender", now.minusDays(9)));

        Pitch falcon = pitch("Falcon Arena", "A floodlit 5-a-side cage with premium third-generation turf, rebound boards and "
                        + "a fast, true surface. Perfect for quick after-work games with friends.",
                "North Wing, Golden Goal Sports Park", PitchSize.FIVE_A_SIDE, SurfaceType.ARTIFICIAL_TURF, 12, "25.00",
                "08:00", "23:00", EnumSet.of(Facility.FLOODLIGHTS, Facility.CHANGING_ROOMS, Facility.PARKING, Facility.WIFI),
                now, "/images/pitches/falcon-arena.svg", "/images/pitches/detail-ball.svg");
        Pitch royal = pitch("Royal Stadium", "Our flagship full-size 11-a-side natural grass pitch with stadium seating, "
                        + "professional goals, dugouts and broadcast-grade floodlights. Ideal for league matches and tournaments.",
                "Main Bowl, Golden Goal Sports Park", PitchSize.ELEVEN_A_SIDE, SurfaceType.NATURAL_GRASS, 30, "120.00",
                "08:00", "23:00", EnumSet.of(Facility.FLOODLIGHTS, Facility.CHANGING_ROOMS, Facility.SHOWERS, Facility.PARKING,
                        Facility.SPECTATOR_SEATING, Facility.FIRST_AID, Facility.CAFE),
                now, "/images/pitches/royal-stadium.svg", "/images/pitches/detail-locker.svg");
        Pitch eagle = pitch("Eagle Park", "A 7-a-side hybrid grass pitch combining natural feel with all-weather durability. "
                        + "Great for academies, corporate leagues and weekend kickabouts.",
                "East Field, Golden Goal Sports Park", PitchSize.SEVEN_A_SIDE, SurfaceType.HYBRID_GRASS, 18, "45.00",
                "09:00", "22:00", EnumSet.of(Facility.FLOODLIGHTS, Facility.CHANGING_ROOMS, Facility.SHOWERS, Facility.EQUIPMENT_RENTAL),
                now, "/images/pitches/eagle-park.svg", "/images/pitches/detail-ball.svg");
        Pitch dome = pitch("Night Owl Dome", "Climate-controlled indoor 5-a-side court with a cushioned sports floor, "
                        + "LED lighting and a viewing gallery. Play in comfort whatever the weather.",
                "Indoor Hall, Golden Goal Sports Park", PitchSize.FIVE_A_SIDE, SurfaceType.INDOOR_COURT, 10, "30.00",
                "10:00", "23:00", EnumSet.of(Facility.CHANGING_ROOMS, Facility.SHOWERS, Facility.CAFE, Facility.WIFI, Facility.SPECTATOR_SEATING),
                now, "/images/pitches/night-owl-dome.svg", "/images/pitches/detail-locker.svg");
        Pitch olive = pitch("Olive Grove Pitch", "A scenic open-air 7-a-side artificial pitch surrounded by olive trees. "
                        + "Relaxed atmosphere, generous run-off areas and free parking.",
                "South Garden, Golden Goal Sports Park", PitchSize.SEVEN_A_SIDE, SurfaceType.ARTIFICIAL_TURF, 16, "40.00",
                "08:00", "21:00", EnumSet.of(Facility.PARKING, Facility.EQUIPMENT_RENTAL, Facility.FIRST_AID),
                now, "/images/pitches/olive-grove.svg", "/images/pitches/detail-ball.svg");
        Pitch training = pitch("Training Ground B", "Secondary training surface currently closed for resurfacing works.",
                "West Annex, Golden Goal Sports Park", PitchSize.SEVEN_A_SIDE, SurfaceType.ARTIFICIAL_TURF, 14, "35.00",
                "08:00", "20:00", EnumSet.of(Facility.PARKING), now, "/images/pitches/olive-grove.svg");
        training.setActive(false);

        rule("Weekend rate", PricingRuleType.WEEKEND, null, EnumSet.of(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY),
                null, null, null, null, "20", now);
        rule("Peak hours (18:00-22:00)", PricingRuleType.PEAK_HOUR, null, null,
                LocalTime.of(18, 0), LocalTime.of(22, 0), null, null, "15", now);
        rule("Morning saver", PricingRuleType.PROMOTION, null,
                EnumSet.of(DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY),
                LocalTime.of(8, 0), LocalTime.of(12, 0), today.minusDays(30), today.plusDays(60), "-20", now);

        BlockedTime maintenance = new BlockedTime();
        maintenance.setPitch(eagle);
        maintenance.setBlockType(BlockType.MAINTENANCE);
        maintenance.setStartTime(today.plusDays(3).atTime(9, 0));
        maintenance.setEndTime(today.plusDays(3).atTime(13, 0));
        maintenance.setReason("Turf grooming and line re-marking");
        maintenance.setCreatedBy(admin.getId());
        maintenance.setCreatedAt(now);
        blockedTimeRepository.save(maintenance);

        if (withBookings) {
            seedBookings(List.of(falcon, royal, eagle, dome, olive), customers, admin, maintenance, now);
        }

        for (User c : customers) {
            notification(c.getId(), NotificationType.WELCOME, "Welcome to Golden Goal Sports Park!",
                    "Your account is ready. Browse our pitches and book your first game.", c.getCreatedAt());
            notification(c.getId(), NotificationType.ANNOUNCEMENT, "New: Morning Saver promotion",
                    "Enjoy 20% off all bookings from 08:00 to 12:00, Sunday to Thursday.", now.minusDays(2));
        }
    }

    private void seedBookings(List<Pitch> pitches, List<User> customers, User admin, BlockedTime maintenance,
                              LocalDateTime now) {
        Random rnd = new Random(20261106L);
        List<PricingRule> rules = pricingRuleRepository.findActiveRules();
        LocalDate today = now.toLocalDate();
        int[] durations = {60, 60, 90, 90, 120};
        for (int offset = -30; offset <= 14; offset++) {
            LocalDate day = today.plusDays(offset);
            for (Pitch pitch : pitches) {
                var window = availabilityService.operatingWindow(pitch, day);
                if (window.isEmpty()) {
                    continue;
                }
                int count = offset < 0 ? rnd.nextInt(4) : rnd.nextInt(3);
                LocalDateTime cursor = day.atTime(window.get().open()).plusHours(rnd.nextInt(3));
                for (int i = 0; i < count; i++) {
                    int duration = durations[rnd.nextInt(durations.length)];
                    LocalDateTime start = cursor.plusMinutes(30L * rnd.nextInt(6));
                    LocalDateTime end = start.plusMinutes(duration);
                    if (end.toLocalTime().isAfter(window.get().close()) || !end.toLocalDate().equals(day)) {
                        break;
                    }
                    cursor = end;
                    boolean hitsMaintenance = maintenance.getPitch().getId().equals(pitch.getId())
                            && AvailabilityService.overlaps(start, end, maintenance.getStartTime(), maintenance.getEndTime());
                    if (hitsMaintenance) {
                        continue;
                    }
                    User customer = customers.get(rnd.nextInt(customers.size()));
                    booking(pitch, customer, admin, start, duration, rules, rnd, now);
                }
            }
        }
        // Guaranteed demo booking for the main demo customer: an upcoming confirmed game.
        Pitch falcon = pitches.get(0);
        LocalDateTime demoStart = today.plusDays(5).atTime(19, 0);
        if (bookingRepository.findOverlapping(falcon.getId(), demoStart, demoStart.plusMinutes(90), BookingStatus.OCCUPYING).isEmpty()) {
            Booking b = booking(falcon, customers.get(0), admin, demoStart, 90, rules, rnd, now);
            b.setStatus(BookingStatus.CONFIRMED);
            b.getPayment().setStatus(PaymentStatus.UNPAID);
        }
    }

    private Booking booking(Pitch pitch, User customer, User admin, LocalDateTime start, int duration,
                            List<PricingRule> rules, Random rnd, LocalDateTime now) {
        BigDecimal price = pricingService.calculate(pitch, start, duration, rules).totalPrice();
        boolean past = start.isBefore(now);
        int roll = rnd.nextInt(100);
        BookingStatus status;
        if (past) {
            status = roll < 72 ? BookingStatus.COMPLETED : roll < 86 ? BookingStatus.CANCELLED
                    : roll < 92 ? BookingStatus.REJECTED : BookingStatus.CONFIRMED;
        } else {
            status = roll < 40 ? BookingStatus.PENDING : roll < 90 ? BookingStatus.CONFIRMED : BookingStatus.CANCELLED;
        }
        LocalDateTime created = start.minusDays(1 + rnd.nextInt(6)).withHour(9 + rnd.nextInt(10));
        if (created.isAfter(now)) {
            created = now.minusHours(1 + rnd.nextInt(48));
        }
        Booking b = new Booking();
        b.setReference(reference(start.toLocalDate(), rnd));
        b.setCustomer(customer);
        b.setPitch(pitch);
        b.setStartTime(start);
        b.setEndTime(start.plusMinutes(duration));
        b.setDurationMinutes(duration);
        b.setTotalPrice(price);
        b.setStatus(status);
        b.setCreatedAt(created);
        b.setUpdatedAt(created);
        if (status == BookingStatus.CANCELLED) {
            b.setStatusReason("Cancelled by customer");
        } else if (status == BookingStatus.REJECTED) {
            b.setStatusReason("Requested slot reserved for league fixture");
        }
        bookingRepository.save(b);

        Payment p = new Payment();
        p.setBooking(b);
        p.setAmount(price);
        p.setMethod(PaymentMethod.CASH_AT_FACILITY);
        p.setStatus(PaymentStatus.UNPAID);
        p.setCreatedAt(created);
        p.setUpdatedAt(created);
        if (status == BookingStatus.COMPLETED) {
            p.setStatus(PaymentStatus.PAID);
            p.setPaidAt(start);
            p.setConfirmedBy(admin);
            p.setMethod(rnd.nextInt(4) == 0 ? PaymentMethod.MANUAL_TRANSFER : PaymentMethod.CASH_AT_FACILITY);
        } else if (status == BookingStatus.CONFIRMED && !past) {
            int r = rnd.nextInt(10);
            if (r < 3) {
                p.setStatus(PaymentStatus.PAID);
                p.setPaidAt(created.plusHours(2));
                p.setConfirmedBy(admin);
                p.setMethod(PaymentMethod.MANUAL_TRANSFER);
                p.setNote("Bank transfer verified");
            } else if (r < 5) {
                p.setStatus(PaymentStatus.PENDING_VERIFICATION);
                p.setMethod(PaymentMethod.MANUAL_TRANSFER);
                p.setNote("Transfer ref TRX-" + (10000 + rnd.nextInt(89999)));
            }
        } else if (status == BookingStatus.CANCELLED && rnd.nextInt(5) == 0) {
            p.setStatus(PaymentStatus.REFUNDED);
            p.setPaidAt(created.plusHours(3));
            p.setConfirmedBy(admin);
            p.setNote("Refunded at facility");
        }
        paymentRepository.save(p);
        b.setPayment(p);

        NotificationType type = switch (status) {
            case CONFIRMED, COMPLETED -> NotificationType.BOOKING_CONFIRMED;
            case CANCELLED -> NotificationType.BOOKING_CANCELLED;
            case REJECTED -> NotificationType.BOOKING_REJECTED;
            default -> NotificationType.BOOKING_CREATED;
        };
        notification(customer.getId(), type, switch (type) {
                    case BOOKING_CONFIRMED -> "Booking confirmed";
                    case BOOKING_CANCELLED -> "Booking cancelled";
                    case BOOKING_REJECTED -> "Booking rejected";
                    default -> "Booking request received";
                }, "Reservation " + b.getReference() + " at " + pitch.getName() + " on " + start.toLocalDate()
                        + " " + start.toLocalTime() + " is " + status.name().toLowerCase() + ".", created)
                .setBookingReference(b.getReference());
        return b;
    }

    private String reference(LocalDate date, Random rnd) {
        while (true) {
            StringBuilder sb = new StringBuilder("FP-").append(REF_DATE.format(date)).append('-');
            for (int i = 0; i < 5; i++) {
                sb.append(REF_ALPHABET.charAt(rnd.nextInt(REF_ALPHABET.length())));
            }
            if (!bookingRepository.existsByReference(sb.toString())) {
                return sb.toString();
            }
        }
    }

    private User user(String email, String password, String name, String phone, Role role, String jobTitle,
                      LocalDateTime now, Permission... permissions) {
        User u = new User(email, passwordEncoder.encode(password), name, phone, role, now.minusDays(90));
        u.setJobTitle(jobTitle);
        if (permissions.length > 0) {
            u.setPermissions(EnumSet.copyOf(Set.of(permissions)));
        }
        return userRepository.save(u);
    }

    private User customer(String email, String name, String phone, String city, String position, LocalDateTime created) {
        User u = new User(email, passwordEncoder.encode(email.equals(CUSTOMER_EMAIL) ? CUSTOMER_PASSWORD : "Player@123"),
                name, phone, Role.CUSTOMER, created);
        userRepository.save(u);
        CustomerProfile cp = new CustomerProfile(u);
        cp.setCity(city);
        cp.setPreferredPosition(position);
        cp.setDateOfBirth(LocalDate.of(1995 + (int) (u.getId() % 8), 1 + (int) (u.getId() % 12), 10));
        profileRepository.save(cp);
        return u;
    }

    private Pitch pitch(String name, String description, String location, PitchSize size, SurfaceType surface,
                        int capacity, String price, String open, String close, Set<Facility> facilities,
                        LocalDateTime now, String... images) {
        Pitch p = new Pitch();
        p.setName(name);
        p.setDescription(description);
        p.setLocation(location);
        p.setSize(size);
        p.setSurface(surface);
        p.setCapacity(capacity);
        p.setHourlyPrice(new BigDecimal(price));
        p.setOpenTime(LocalTime.parse(open));
        p.setCloseTime(LocalTime.parse(close));
        p.setFacilities(EnumSet.copyOf(facilities));
        p.setActive(true);
        p.setCreatedAt(now);
        p.setUpdatedAt(now);
        for (int i = 0; i < images.length; i++) {
            p.getImages().add(new PitchImage(p, images[i], i == 0 ? name : "Facilities at " + name, i, now));
        }
        return pitchRepository.save(p);
    }

    private void rule(String name, PricingRuleType type, Pitch pitch, Set<DayOfWeek> days, LocalTime start, LocalTime end,
                      LocalDate from, LocalDate to, String percent, LocalDateTime now) {
        PricingRule r = new PricingRule();
        r.setName(name);
        r.setRuleType(type);
        r.setPitch(pitch);
        r.setDays(days);
        r.setStartTime(start);
        r.setEndTime(end);
        r.setValidFrom(from);
        r.setValidTo(to);
        r.setPercentChange(new BigDecimal(percent));
        r.setActive(true);
        r.setCreatedAt(now);
        pricingRuleRepository.save(r);
    }

    private Notification notification(Long userId, NotificationType type, String title, String message, LocalDateTime at) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setRead(at.isBefore(LocalDateTime.now(clock).minusDays(3)));
        n.setCreatedAt(at);
        return notificationRepository.save(n);
    }
}
