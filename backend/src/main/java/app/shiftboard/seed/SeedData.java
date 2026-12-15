package app.shiftboard.seed;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Two fictional agencies with their qualifications, settings, dashboard users, workers, clients,
 * locations, shifts, shift templates, a few claims, a waitlist, the hours of past shifts and the
 * staff requests of a client. The rows are written with plain SQL, like a migration would,
 * because nothing in the application creates agencies, dashboard users or clients yet. Runs once:
 * a database that has the demo agency is left alone.
 */
@Component
@Profile("local")
class SeedData implements ApplicationRunner {

    static final String DONAU_SIGNUP_CODE = "donau-demo";
    static final String ALPEN_SIGNUP_CODE = "alpen-demo";

    private static final Logger log = LoggerFactory.getLogger(SeedData.class);

    private final JdbcClient jdbc;
    private final String passwordHash;

    SeedData(JdbcClient jdbc, PasswordEncoder passwordEncoder, @Value("${shiftboard.seed.password}") String password) {
        this.jdbc = jdbc;
        this.passwordHash = passwordEncoder.encode(password);
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var seeded = jdbc.sql("select exists (select 1 from agency where signup_code = ?)")
                .param(DONAU_SIGNUP_CODE).query(Boolean.class).single();
        if (seeded) {
            return;
        }
        seedDonauPersonal();
        seedAlpenEvents();
        log.info("Seeded the demo agencies");
    }

    private void seedDonauPersonal() {
        var agency = agency("Donau Personal", DONAU_SIGNUP_CODE);
        // Workers check in and out in the app (ADR 0028); clients log in to the portal (ADR 0032).
        jdbc.sql("""
                update agency set features = '{"contactButton": false, "checkIn": true, "clientPortal": true}'
                where id = ?
                """)
                .param(agency).update();
        // Full shifts have a waitlist (ADR 0029); the other settings are the defaults.
        jdbc.sql("""
                update agency set settings = '{"autoConfirm": false, "cancellationDeadlineHours": 24, "waitlist": true}'
                where id = ?
                """).param(agency).update();
        var service = qualification(agency, "Service");
        var bar = qualification(agency, "Bar");
        var warehouseSkill = qualification(agency, "Warehouse");
        var forkliftLicence = qualification(agency, "Forklift licence");

        staff(agency, "admin.donau@example.com", "ADMIN", "Martina", "Leitner", null);
        var dispatcher = staff(
                agency, "dispatcher1.donau@example.com", "DISPATCHER", "Anna", "Berger", "+43 660 5550191");
        staff(agency, "dispatcher2.donau@example.com", "DISPATCHER", "Markus", "Huber", null);

        var logistics = client(agency, "Nordlicht Logistik");
        var warehouse = location(agency, logistics, "Linz Central Warehouse", "Hafenstraße 12, 4020 Linz");
        var depot = location(agency, logistics, "Wels Freight Terminal", "Terminalstraße 5, 4600 Wels");
        var hotel = client(agency, "Hotel Lindenhof");
        var ballroom = location(agency, hotel, "Ballroom", "Lindenallee 3, 4040 Linz");
        var catering = client(agency, "Genusswerk Catering");
        var hall = location(agency, catering, "Wels Exhibition Hall", "Messeplatz 1, 4600 Wels");

        var warehouseHelp = shift(agency, logistics, warehouse, dispatcher, "Warehouse Support",
                "Bring safety shoes. Meet at gate 3.", 1, 6, 8, false, "16.50", 5, "PUBLISHED",
                warehouseSkill);
        var weddingService = shift(agency, hotel, ballroom, dispatcher, "Wedding Service",
                "Black trousers, white shirt. Meet at reception.", 2, 16, 8, true, "15.00", 6, "PUBLISHED",
                service);
        var weddingBar = shift(agency, hotel, ballroom, dispatcher, "Wedding Bartender", null, 2, 17, 7, true,
                "17.50", 2, "PUBLISHED", bar);
        // Full, with a waitlist, and more than a day away: a worker who drops out hands the spot to the first in line.
        var forklift = shift(agency, logistics, depot, dispatcher, "Forklift Driver", "Don't forget your forklift licence.",
                3, 7, 8, false, "19.00", 2, "PUBLISHED", warehouseSkill, forkliftLicence);
        shift(agency, catering, hall, dispatcher, "Trade Fair Setup", null, 5, 8, 6, true, "14.50", 8,
                "PUBLISHED");
        shift(agency, catering, hall, dispatcher, "Company Party Service", null, 9, 17, 6, true, "15.50", 10, "DRAFT",
                service);
        // Took place three days ago, so that no-shows can be marked and hours approved.
        var inventory = shift(agency, logistics, warehouse, dispatcher, "Stocktaking", null, -3, 7, 8, false, "16.50", 3,
                "COMPLETED", warehouseSkill);
        // Took place about a month ago; its hours are approved, so the payroll export has rows.
        var fair = shift(agency, catering, hall, dispatcher, "Trade Fair Setup", null, -30, 8, 6, true, "14.50", 4,
                "COMPLETED");
        // Called off by the agency; the client portal shows it as cancelled.
        shift(agency, logistics, warehouse, dispatcher, "Goods Receiving", null, 4, 6, 8, false, "16.50", 3, "CANCELLED",
                warehouseSkill);
        // Starts shortly after the data is seeded, so that check-in can be tried right away.
        var conference = shiftInMinutes(agency, hotel, ballroom, dispatcher, "Conference Service",
                "Black trousers, white shirt. Meet at reception.", 20, 6, "15.00", 2, service);

        // Jobs that come up again and again, one of them overnight.
        template(agency, "Warehouse early shift", logistics, warehouse, "Warehouse Support",
                "Bring safety shoes. Meet at gate 3.", "07:00", 8 * 60, false, "16.50", 5, warehouseSkill);
        template(agency, "Forklift Wels", logistics, depot, "Forklift Driver", "Don't forget your forklift licence.",
                "06:00", 8 * 60, false, "19.00", 2, warehouseSkill, forkliftLicence);
        template(agency, "Banquet evening", hotel, ballroom, "Banquet Service",
                "Black trousers, white shirt. Meet at reception.", "17:00", 6 * 60, true, "15.00", 6,
                service);
        template(agency, "Trade fair night teardown", catering, hall, "Trade Fair Teardown", "Work gloves are provided.",
                "22:00", 8 * 60, true, "16.00", 8);

        var lena = worker(agency, 1,"Lena", "Hofer", "1996-03-14", "ACTIVE", 60, service, bar);
        var jakob = worker(agency, 2, "Jakob", "Steiner", "1988-11-02", "ACTIVE", 52, warehouseSkill, forkliftLicence);
        var mira = worker(agency, 3, "Mira", "Aigner", "2001-07-23", "ACTIVE", 45, service);
        var felix = worker(agency, 4, "Felix", "Brandner", "1993-01-30", "ACTIVE", 31, bar);
        var sophie = worker(agency, 5, "Sophie", "Lechner", "1999-09-08", "ACTIVE", 24, service, bar);
        var paul = worker(agency, 6, "Paul", "Winkler", "1985-05-19", "ACTIVE", 17, warehouseSkill);
        worker(agency, 7, "Simon", "Egger", "1979-12-11", "INACTIVE", 12, service);
        worker(agency, 8, "Emma", "Koller", "2003-04-27", "PENDING", 3, service);
        worker(agency, 9, "Lukas", "Reiter", "1991-08-05", "PENDING", 2, warehouseSkill, forkliftLicence);
        worker(agency, 10, "Nina", "Hauser", "2005-02-16", "PENDING", 1);
        worker(agency, 11, "David", "Pichler", "1997-10-21", "PENDING", 0, bar);

        // Lena has a claim of her own and a confirmed spot at the conference, the warehouse shift has
        // two spots taken (one confirmed) and the bar is full. Jakob and Paul worked the inventory and
        // the fair.
        claim(agency, weddingService, lena, "PENDING");
        claim(agency, warehouseHelp, jakob, "CONFIRMED");
        claim(agency, warehouseHelp, paul, "PENDING");
        claim(agency, weddingBar, felix, "PENDING");
        claim(agency, weddingBar, sophie, "PENDING");
        claim(agency, inventory, jakob, "COMPLETED");
        claim(agency, inventory, paul, "COMPLETED");
        claim(agency, fair, jakob, "COMPLETED");
        claim(agency, fair, paul, "COMPLETED");
        claim(agency, conference, lena, "CONFIRMED");

        // The forklift shift is full with Jakob and Paul confirmed; Lena, Mira and Sophie wait in that
        // order. Lena moves up when Jakob or Paul drops out.
        claim(agency, forklift, jakob, "CONFIRMED");
        claim(agency, forklift, paul, "CONFIRMED");
        waitlist(agency, forklift, lena, 3 * 60);
        waitlist(agency, forklift, mira, 2 * 60);
        waitlist(agency, forklift, sophie, 45);

        // Both checked in at the inventory; Jakob's hours are approved, Paul's wait for a dispatcher.
        // The fair was approved from the planned times.
        checkInAndOut(inventory, jakob, -8, 8 * 60 + 6);
        checkInAndOut(inventory, paul, -2, 8 * 60 + 20);
        approveHours(inventory, jakob, 0, 8 * 60, 30, dispatcher);
        approveHours(fair, jakob, 0, 6 * 60 + 15, 0, dispatcher);
        approveHours(fair, paul, 0, 6 * 60, 0, dispatcher);

        // Nordlicht Logistik sees its shifts in the client portal: Petra has set her password, Karl
        // was invited and has not, so the agency can create a new setup link for him.
        var petra = clientUser(agency, logistics, "kunde.nordlicht@example.com", "Petra", "Wimmer", "ACTIVE");
        clientUser(agency, logistics, "karl.huber.nordlicht@example.com", "Karl", "Huber", "INVITED");

        // Petra has asked for staff (ADR 0032): two requests wait for a dispatcher, the warehouse help
        // came from one, one was declined and one she took back herself.
        staffRequest(agency, logistics, warehouse, petra, "Order Picking", "Bring safety shoes.", 6, 6, 8,
                false, 4, "OPEN", null, null, 1);
        staffRequest(agency, logistics, depot, petra, "Forklift Driver", "Valid forklift licence required.", 8, 7, 8,
                true, 2, "OPEN", null, null, 0);
        staffRequest(agency, logistics, warehouse, petra, "Warehouse Support", "Gate 3, please be on time.", 1, 6, 8,
                false, 5, "ACCEPTED", warehouseHelp, null, 4);
        staffRequest(agency, logistics, warehouse, petra, "Weekend Stocktaking", null, 12, 8, 6, false, 6,
                "DECLINED", null, "Sorry, we're fully booked that weekend.", 3);
        staffRequest(agency, logistics, depot, petra, "Loading", null, 10, 14, 4, false, 3, "WITHDRAWN", null, null,
                5);

        // Lena asked about the wedding and has no answer yet; Jakob got his confirmation.
        var lenaChat = conversation(agency, lena);
        message(agency, lenaChat, weddingService, null, true, "TEXT", null,
                "Hi, is there staff parking on site?", 2, false);
        var jakobChat = conversation(agency, jakob);
        message(agency, jakobChat, warehouseHelp, null, false, "SYSTEM", "CLAIM_CONFIRMED",
                "Your shift “Warehouse Support” is confirmed.", 30, true);
        message(agency, jakobChat, warehouseHelp, dispatcher, false, "TEXT", null,
                "Thanks for stepping in! Please report to gate 3.", 25, true);
    }

    private UUID conversation(UUID agencyId, UUID workerId) {
        return jdbc.sql("""
                insert into conversation (id, agency_id, worker_id, last_message_at)
                values (uuidv7(), ?, ?, now()) returning id
                """).params(agencyId, workerId).query(UUID.class).single();
    }

    /** A message written {@code minutesAgo}, read by the other side if {@code read}. */
    private void message(
            UUID agencyId, UUID conversationId, UUID shiftId, UUID senderUserId, boolean fromWorker, String type,
            String event, String body, int minutesAgo, boolean read) {
        jdbc.sql("""
                insert into message (
                    id, agency_id, conversation_id, shift_id, sender_user_id, from_worker, type, event, body,
                    created_at, read_at)
                values (uuidv7(), ?, ?, ?, ?, ?, ?, ?, ?, now() - make_interval(mins => ?),
                        case when ? then now() end)
                """)
                .params(agencyId, conversationId, shiftId, senderUserId, fromWorker, type, event, body, minutesAgo,
                        read)
                .update();
        jdbc.sql("""
                update conversation set last_message_at = greatest(last_message_at, now() - make_interval(mins => ?))
                where id = ?
                """).params(minutesAgo, conversationId).update();
    }

    private void seedAlpenEvents() {
        var agency = agency("Alpen Events", ALPEN_SIGNUP_CODE);
        // Confirms claims right away and lets workers drop out until twelve hours before the start.
        jdbc.sql("update agency set settings = '{\"autoConfirm\": true, \"cancellationDeadlineHours\": 12}' where id = ?")
                .param(agency).update();
        var service = qualification(agency, "Service");
        qualification(agency, "Security");

        var dispatcher = staff(
                agency, "dispatcher.alpen@example.com", "DISPATCHER", "Julia", "Moser", "+43 660 5550192");

        var arena = client(agency, "Gipfelarena");
        var stadium = location(agency, arena, "Main Entrance", "Arenaweg 2, 6020 Innsbruck");
        shift(agency, arena, stadium, dispatcher, "Concert Admission", null, 4, 17, 6, true, "15.00", 12, "PUBLISHED",
                service);
        template(agency, "Concert Admission", arena, stadium, "Concert Admission", null, "17:00", 6 * 60, true, "15.00",
                12, service);

        worker(agency, 12,"Tobias", "Gruber", "1990-06-09", "ACTIVE", 20, service);
    }

    private UUID agency(String name, String signupCode) {
        return jdbc.sql("insert into agency (id, name, signup_code) values (uuidv7(), ?, ?) returning id")
                .params(name, signupCode).query(UUID.class).single();
    }

    private UUID qualification(UUID agencyId, String name) {
        return jdbc.sql("insert into qualification (id, agency_id, name) values (uuidv7(), ?, ?) returning id")
                .params(agencyId, name).query(UUID.class).single();
    }

    private UUID account(UUID agencyId, String email, String role) {
        return staff(agencyId, email, role, null, null, null);
    }

    /** A dispatcher or admin. Unlike workers, they carry their name and phone on the account. */
    private UUID staff(UUID agencyId, String email, String role, String firstName, String lastName, String phone) {
        return jdbc.sql("""
                insert into user_account (id, agency_id, email, password_hash, role, first_name, last_name, phone)
                values (uuidv7(), ?, ?, ?, ?, ?, ?, ?) returning id
                """).params(agencyId, email, passwordHash, role, firstName, lastName, phone)
                .query(UUID.class).single();
    }

    /** A user at a client (ADR 0032); an invited one has no password yet. */
    private UUID clientUser(
            UUID agencyId, UUID clientId, String email, String firstName, String lastName, String status) {
        return jdbc.sql("""
                insert into user_account (
                    id, agency_id, email, password_hash, role, first_name, last_name, client_id, status)
                values (uuidv7(), ?, ?, ?, 'CLIENT', ?, ?, ?, ?) returning id
                """)
                .params(agencyId, email, "INVITED".equals(status) ? null : passwordHash, firstName, lastName,
                        clientId, status)
                .query(UUID.class).single();
    }

    /**
     * A client's request for staff that starts {@code inDays} days from today at {@code startHour}
     * o'clock in Vienna, sent {@code sentDaysAgo} days ago. A handled one was decided a day later.
     */
    private void staffRequest(
            UUID agencyId, UUID clientId, UUID locationId, UUID requestedBy, String role, String notes, int inDays,
            int startHour, int hours, boolean endIsEstimate, int workerCount, String status, UUID shiftId,
            String declineReason, int sentDaysAgo) {
        jdbc.sql("""
                with start as (
                    select (date_trunc('day', now() at time zone 'Europe/Vienna')
                            + make_interval(days => ?, hours => ?)) at time zone 'Europe/Vienna' as at
                ), sent as (
                    select now() - make_interval(days => ?) as at
                )
                insert into staff_request (
                    id, agency_id, client_id, location_id, requested_by, role, starts_at, ends_at, end_is_estimate,
                    worker_count, notes, status, decline_reason, shift_id, decided_at, created_at, updated_at)
                select uuidv7(), ?, ?, ?, ?, ?, start.at, start.at + make_interval(hours => ?), ?, ?, ?, ?, ?, ?,
                       case when ? = 'OPEN' then null else sent.at + interval '1 day' end, sent.at, sent.at
                from start, sent
                """)
                .params(
                        inDays, startHour, sentDaysAgo, agencyId, clientId, locationId, requestedBy, role, hours,
                        endIsEstimate, workerCount, notes, status, declineReason, shiftId, status)
                .update();
    }

    private UUID client(UUID agencyId, String name) {
        return jdbc.sql("insert into client (id, agency_id, name) values (uuidv7(), ?, ?) returning id")
                .params(agencyId, name).query(UUID.class).single();
    }

    private UUID location(UUID agencyId, UUID clientId, String name, String address) {
        return jdbc.sql("""
                insert into location (id, agency_id, client_id, name, address)
                values (uuidv7(), ?, ?, ?, ?) returning id
                """).params(agencyId, clientId, name, address).query(UUID.class).single();
    }

    /** A shift that starts {@code inDays} days from today at {@code startHour} o'clock in Vienna. */
    private UUID shift(
            UUID agencyId, UUID clientId, UUID locationId, UUID contactUserId, String title, String description,
            int inDays, int startHour, int hours, boolean endIsEstimate, String hourlyRate, int slots, String status,
            UUID... qualificationIds) {
        var shiftId = jdbc.sql("""
                with start as (
                    select (date_trunc('day', now() at time zone 'Europe/Vienna')
                            + make_interval(days => ?, hours => ?)) at time zone 'Europe/Vienna' as at
                )
                insert into shift (
                    id, agency_id, client_id, location_id, contact_user_id, title, description, starts_at, ends_at,
                    end_is_estimate, hourly_rate, slots, status)
                select uuidv7(), ?, ?, ?, ?, ?, ?, start.at, start.at + make_interval(hours => ?), ?, ?, ?, ?
                from start
                returning id
                """)
                .params(
                        inDays, startHour, agencyId, clientId, locationId, contactUserId, title, description, hours,
                        endIsEstimate, new BigDecimal(hourlyRate), slots, status)
                .query(UUID.class).single();
        for (var qualificationId : qualificationIds) {
            jdbc.sql("insert into shift_qualification (shift_id, qualification_id) values (?, ?)")
                    .params(shiftId, qualificationId).update();
        }
        return shiftId;
    }

    /** A published shift that starts {@code inMinutes} minutes from now, on the full minute. */
    private UUID shiftInMinutes(
            UUID agencyId, UUID clientId, UUID locationId, UUID contactUserId, String title, String description,
            int inMinutes, int hours, String hourlyRate, int slots, UUID... qualificationIds) {
        var shiftId = jdbc.sql("""
                with start as (select date_trunc('minute', now()) + make_interval(mins => ?) as at)
                insert into shift (
                    id, agency_id, client_id, location_id, contact_user_id, title, description, starts_at, ends_at,
                    end_is_estimate, hourly_rate, slots, status)
                select uuidv7(), ?, ?, ?, ?, ?, ?, start.at, start.at + make_interval(hours => ?), false, ?, ?,
                       'PUBLISHED'
                from start
                returning id
                """)
                .params(
                        inMinutes, agencyId, clientId, locationId, contactUserId, title, description, hours,
                        new BigDecimal(hourlyRate), slots)
                .query(UUID.class).single();
        for (var qualificationId : qualificationIds) {
            jdbc.sql("insert into shift_qualification (shift_id, qualification_id) values (?, ?)")
                    .params(shiftId, qualificationId).update();
        }
        return shiftId;
    }

    /** The worker checked in and out, the given minutes after the start of the shift. */
    private void checkInAndOut(UUID shiftId, UUID workerId, int inMinutes, int outMinutes) {
        jdbc.sql("""
                update assignment set checked_in_at = starts_at + make_interval(mins => ?),
                                      checked_out_at = starts_at + make_interval(mins => ?)
                where shift_id = ? and worker_id = ?
                """).params(inMinutes, outMinutes, shiftId, workerId).update();
    }

    /** A dispatcher approved the hours, from and to the given minutes after the start of the shift. */
    private void approveHours(
            UUID shiftId, UUID workerId, int fromMinutes, int toMinutes, int breakMinutes, UUID approvedBy) {
        jdbc.sql("""
                update assignment set worked_started_at = starts_at + make_interval(mins => ?),
                                      worked_ended_at = starts_at + make_interval(mins => ?),
                                      break_minutes = ?,
                                      hours_approved_at = ends_at + interval '1 day',
                                      hours_approved_by = ?
                where shift_id = ? and worker_id = ?
                """).params(fromMinutes, toMinutes, breakMinutes, approvedBy, shiftId, workerId).update();
    }

    /** A shift template starting at {@code startTime}, a local time of day as {@code hh:mm} (ADR 0025). */
    private void template(
            UUID agencyId, String name, UUID clientId, UUID locationId, String title, String description,
            String startTime, int durationMinutes, boolean endIsEstimate, String hourlyRate, int slots,
            UUID... qualificationIds) {
        var templateId = jdbc.sql("""
                insert into shift_template (
                    id, agency_id, name, client_id, location_id, title, description, start_time, duration_minutes,
                    end_is_estimate, hourly_rate, slots)
                values (uuidv7(), ?, ?, ?, ?, ?, ?, ?::time, ?, ?, ?, ?) returning id
                """)
                .params(
                        agencyId, name, clientId, locationId, title, description, startTime,
                        durationMinutes, endIsEstimate, new BigDecimal(hourlyRate), slots)
                .query(UUID.class).single();
        for (var qualificationId : qualificationIds) {
            jdbc.sql("insert into shift_template_qualification (shift_template_id, qualification_id) values (?, ?)")
                    .params(templateId, qualificationId).update();
        }
    }

    /**
     * A claim of the worker on the shift, with its spot counted. Claimed a week before the start
     * at the latest, decided on right away unless pending.
     */
    private void claim(UUID agencyId, UUID shiftId, UUID workerId, String status) {
        jdbc.sql("""
                insert into assignment (
                    id, agency_id, shift_id, worker_id, status, starts_at, ends_at, claimed_at, decided_at)
                select uuidv7(), ?, s.id, ?, ?, s.starts_at, s.ends_at, c.at, case when ? = 'PENDING' then null else c.at end
                from shift s, lateral (select least(now(), s.starts_at - interval '7 days') as at) c
                where s.id = ?
                """).params(agencyId, workerId, status, status, shiftId).update();
        jdbc.sql("update shift set taken_slots = taken_slots + 1 where id = ?").param(shiftId).update();
    }

    /** A place on the waitlist of the shift, joined the given minutes ago; it holds no spot (ADR 0029). */
    private void waitlist(UUID agencyId, UUID shiftId, UUID workerId, int joinedMinutesAgo) {
        jdbc.sql("""
                insert into assignment (id, agency_id, shift_id, worker_id, status, starts_at, ends_at, claimed_at)
                select uuidv7(), ?, s.id, ?, 'WAITLISTED', s.starts_at, s.ends_at, now() - make_interval(mins => ?)
                from shift s
                where s.id = ?
                """).params(agencyId, workerId, joinedMinutesAgo, shiftId).update();
    }

    private UUID worker(
            UUID agencyId, int number, String firstName, String lastName, String dateOfBirth, String status,
            int signedUpDaysAgo, UUID... qualificationIds) {
        var email = (firstName + "." + lastName + "@example.com").toLowerCase(Locale.ROOT);
        var phone = "+43 660 55501%02d".formatted(number);
        var accountId = account(agencyId, email, "WORKER");
        var workerId = jdbc.sql("""
                insert into worker (
                    id, agency_id, user_account_id, first_name, last_name, date_of_birth, phone, status, created_at)
                values (uuidv7(), ?, ?, ?, ?, ?, ?, ?, now() - make_interval(days => ?)) returning id
                """)
                .params(
                        agencyId, accountId, firstName, lastName, LocalDate.parse(dateOfBirth), phone, status,
                        signedUpDaysAgo)
                .query(UUID.class).single();
        for (var qualificationId : qualificationIds) {
            jdbc.sql("insert into worker_qualification (worker_id, qualification_id) values (?, ?)")
                    .params(workerId, qualificationId).update();
        }
        return workerId;
    }
}
