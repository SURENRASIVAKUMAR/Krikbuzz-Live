package com.krikbuzz.live.config;

import com.krikbuzz.live.entity.*;
import com.krikbuzz.live.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Configuration
public class SeedDataConfig {

    @Value("${krikbuzz.admin.email}")
    private String adminEmail;

    @Value("${krikbuzz.admin.password}")
    private String adminPassword;

    @Value("${krikbuzz.admin.name}")
    private String adminName;

    @Bean
    @Order(1)
    public CommandLineRunner seedBaseData(
            UserRepository userRepository,
            TeamRepository teamRepository,
            PlayerRepository playerRepository,
            MatchRepository matchRepository,
            InningsRepository inningsRepository,
            BallRepository ballRepository,
            NotificationRepository notificationRepository,
            PasswordEncoder passwordEncoder) {
        return args -> seedTransactional(
                userRepository, teamRepository, playerRepository,
                matchRepository, inningsRepository, ballRepository, notificationRepository, passwordEncoder);
    }

    @Transactional
    protected void seedTransactional(
            UserRepository userRepository,
            TeamRepository teamRepository,
            PlayerRepository playerRepository,
            MatchRepository matchRepository,
            InningsRepository inningsRepository,
            BallRepository ballRepository,
            NotificationRepository notificationRepository,
            PasswordEncoder passwordEncoder) {

        // 1. Controlled admin provisioning
        String normalizedAdmin = adminEmail.trim().toLowerCase();
        if (!userRepository.existsByEmailIgnoreCase(normalizedAdmin)) {
            User admin = new User();
            admin.setEmail(normalizedAdmin);
            admin.setName(adminName);
            admin.setPasswordHash(passwordEncoder.encode(adminPassword));
            admin.setRole(Role.ADMIN);
            admin.setAvatarColor("#f59e0b");
            admin.setFavoriteTeam("IND");
            userRepository.save(admin);
        }

        // Seed a demo fan account for easy walkthrough/testing
        if (!userRepository.existsByEmailIgnoreCase("fan@krikbuzz.live")) {
            User fan = new User();
            fan.setEmail("fan@krikbuzz.live");
            fan.setName("Aarav Sharma");
            fan.setPasswordHash(passwordEncoder.encode("Fan@12345"));
            fan.setRole(Role.FAN);
            fan.setAvatarColor("#10b981");
            fan.setFavoriteTeam("IND");
            userRepository.save(fan);
        }

        // 2. Seed teams & players
        Team ind = ensureTeam(teamRepository, "IND", "India", "IND", "#0066cc", "#ff9933", "🇮🇳");
        Team aus = ensureTeam(teamRepository, "AUS", "Australia", "AUS", "#ffcd00", "#00843d", "🇦🇺");
        Team eng = ensureTeam(teamRepository, "ENG", "England", "ENG", "#012169", "#c8102e", "🏴󠁧󠁢󠁥󠁮󠁧󠁿");
        Team sa = ensureTeam(teamRepository, "SA", "South Africa", "SA", "#007a4d", "#ffb612", "🇿🇦");

        ensureSquad(playerRepository, ind, List.of(
                new PlayerSeed("Rohit Sharma", Player.PlayerRole.BATTER, "Right-hand bat", "Right-arm offbreak", 45, 1),
                new PlayerSeed("Yashasvi Jaiswal", Player.PlayerRole.BATTER, "Left-hand bat", "Legbreak", 64, 2),
                new PlayerSeed("Virat Kohli", Player.PlayerRole.BATTER, "Right-hand bat", "Right-arm medium", 18, 3),
                new PlayerSeed("Suryakumar Yadav", Player.PlayerRole.BATTER, "Right-hand bat", "Right-arm offbreak", 63, 4),
                new PlayerSeed("Rishabh Pant", Player.PlayerRole.WICKET_KEEPER, "Left-hand bat", null, 17, 5),
                new PlayerSeed("Hardik Pandya", Player.PlayerRole.ALL_ROUNDER, "Right-hand bat", "Right-arm fast-medium", 33, 6),
                new PlayerSeed("Ravindra Jadeja", Player.PlayerRole.ALL_ROUNDER, "Left-hand bat", "Slow left-arm orthodox", 8, 7),
                new PlayerSeed("Axar Patel", Player.PlayerRole.ALL_ROUNDER, "Left-hand bat", "Slow left-arm orthodox", 20, 8),
                new PlayerSeed("Kuldeep Yadav", Player.PlayerRole.BOWLER, "Left-hand bat", "Left-arm wrist-spin", 23, 9),
                new PlayerSeed("Jasprit Bumrah", Player.PlayerRole.BOWLER, "Right-hand bat", "Right-arm fast", 93, 10),
                new PlayerSeed("Arshdeep Singh", Player.PlayerRole.BOWLER, "Left-hand bat", "Left-arm medium-fast", 2, 11)
        ));

        ensureSquad(playerRepository, aus, List.of(
                new PlayerSeed("Travis Head", Player.PlayerRole.BATTER, "Left-hand bat", "Right-arm offbreak", 62, 1),
                new PlayerSeed("Mitchell Marsh", Player.PlayerRole.ALL_ROUNDER, "Right-hand bat", "Right-arm medium-fast", 8, 2),
                new PlayerSeed("Steve Smith", Player.PlayerRole.BATTER, "Right-hand bat", "Legbreak", 49, 3),
                new PlayerSeed("Glenn Maxwell", Player.PlayerRole.ALL_ROUNDER, "Right-hand bat", "Right-arm offbreak", 32, 4),
                new PlayerSeed("Marcus Stoinis", Player.PlayerRole.ALL_ROUNDER, "Right-hand bat", "Right-arm medium", 17, 5),
                new PlayerSeed("Josh Inglis", Player.PlayerRole.WICKET_KEEPER, "Right-hand bat", null, 48, 6),
                new PlayerSeed("Tim David", Player.PlayerRole.BATTER, "Right-hand bat", "Right-arm offbreak", 85, 7),
                new PlayerSeed("Pat Cummins", Player.PlayerRole.BOWLER, "Right-hand bat", "Right-arm fast", 30, 8),
                new PlayerSeed("Mitchell Starc", Player.PlayerRole.BOWLER, "Left-hand bat", "Left-arm fast", 56, 9),
                new PlayerSeed("Adam Zampa", Player.PlayerRole.BOWLER, "Right-hand bat", "Legbreak googly", 88, 10),
                new PlayerSeed("Josh Hazlewood", Player.PlayerRole.BOWLER, "Left-hand bat", "Right-arm fast-medium", 38, 11)
        ));

        ensureSquad(playerRepository, eng, List.of(
                new PlayerSeed("Phil Salt", Player.PlayerRole.WICKET_KEEPER, "Right-hand bat", null, 61, 1),
                new PlayerSeed("Jos Buttler", Player.PlayerRole.WICKET_KEEPER, "Right-hand bat", null, 63, 2),
                new PlayerSeed("Harry Brook", Player.PlayerRole.BATTER, "Right-hand bat", "Right-arm medium", 88, 3),
                new PlayerSeed("Liam Livingstone", Player.PlayerRole.ALL_ROUNDER, "Right-hand bat", "Right-arm legbreak", 23, 4),
                new PlayerSeed("Sam Curran", Player.PlayerRole.ALL_ROUNDER, "Left-hand bat", "Left-arm medium-fast", 58, 5),
                new PlayerSeed("Jofra Archer", Player.PlayerRole.BOWLER, "Right-hand bat", "Right-arm fast", 22, 6),
                new PlayerSeed("Adil Rashid", Player.PlayerRole.BOWLER, "Right-hand bat", "Legbreak", 95, 7),
                new PlayerSeed("Mark Wood", Player.PlayerRole.BOWLER, "Right-hand bat", "Right-arm fast", 33, 8)
        ));

        ensureSquad(playerRepository, sa, List.of(
                new PlayerSeed("Quinton de Kock", Player.PlayerRole.WICKET_KEEPER, "Left-hand bat", null, 12, 1),
                new PlayerSeed("Reeza Hendricks", Player.PlayerRole.BATTER, "Right-hand bat", "Right-arm offbreak", 17, 2),
                new PlayerSeed("Aiden Markram", Player.PlayerRole.ALL_ROUNDER, "Right-hand bat", "Right-arm offbreak", 4, 3),
                new PlayerSeed("Heinrich Klaasen", Player.PlayerRole.WICKET_KEEPER, "Right-hand bat", null, 45, 4),
                new PlayerSeed("David Miller", Player.PlayerRole.BATTER, "Left-hand bat", null, 10, 5),
                new PlayerSeed("Marco Jansen", Player.PlayerRole.ALL_ROUNDER, "Right-hand bat", "Left-arm fast", 70, 6),
                new PlayerSeed("Kagiso Rabada", Player.PlayerRole.BOWLER, "Left-hand bat", "Right-arm fast", 25, 7),
                new PlayerSeed("Anrich Nortje", Player.PlayerRole.BOWLER, "Right-hand bat", "Right-arm fast", 20, 8)
        ));

        // 3. Seed primary live demo match ("demo")
        if (!matchRepository.existsById("demo")) {
            Match demo = new Match();
            demo.setId("demo");
            demo.setTitle("India vs Australia • 1st T20I");
            demo.setFormat("T20");
            demo.setOversLimit(20);
            demo.setVenue("Melbourne Cricket Ground (MCG)");
            demo.setStatus(Match.MatchStatus.LIVE);
            demo.setTeamA(ind);
            demo.setTeamB(aus);
            demo.setCurrentInningsNumber(1);
            demo.setNextSeq(1);
            demo.setTossInfo("India won the toss and elected to bat first");
            demo.setStartedAt(Instant.now());
            demo.setUpdatedAt(Instant.now());
            matchRepository.save(demo);

            Innings inn1 = new Innings();
            inn1.setMatch(demo);
            inn1.setInningsNumber(1);
            inn1.setBattingTeam(ind);
            inn1.setBowlingTeam(aus);
            inningsRepository.save(inn1);

            Notification welcomeNotif = new Notification();
            welcomeNotif.setMatchId("demo");
            welcomeNotif.setTitle("Match Live: IND vs AUS");
            welcomeNotif.setMessage("1st T20I at Melbourne Cricket Ground is underway. Predict each over to climb the leaderboard!");
            welcomeNotif.setType(Notification.NotificationType.SYSTEM);
            notificationRepository.save(welcomeNotif);
        } else {
            // Ensure sequence counter remains strictly ahead of persisted balls across restarts
            matchRepository.findById("demo").ifPresent(demo -> {
                int maxSeq = ballRepository.findMaxSeqByMatchId("demo");
                if (demo.getNextSeq() <= maxSeq) {
                    demo.setNextSeq(maxSeq + 1);
                    matchRepository.save(demo);
                }
            });
        }

        // 4. Seed upcoming & recent matches for rich Match Centre / Home page
        if (!matchRepository.existsById("eng-sa-t20")) {
            Match upcoming = new Match();
            upcoming.setId("eng-sa-t20");
            upcoming.setTitle("England vs South Africa • 2nd T20I");
            upcoming.setFormat("T20");
            upcoming.setOversLimit(20);
            upcoming.setVenue("Lord's Cricket Ground, London");
            upcoming.setStatus(Match.MatchStatus.UPCOMING);
            upcoming.setTeamA(eng);
            upcoming.setTeamB(sa);
            upcoming.setCurrentInningsNumber(1);
            upcoming.setNextSeq(1);
            upcoming.setTossInfo("Starts today at 19:00 UTC");
            upcoming.setUpdatedAt(Instant.now().minusSeconds(1800));
            matchRepository.save(upcoming);

            Innings inn1 = new Innings();
            inn1.setMatch(upcoming);
            inn1.setInningsNumber(1);
            inn1.setBattingTeam(eng);
            inn1.setBowlingTeam(sa);
            inningsRepository.save(inn1);
        }

        if (!matchRepository.existsById("ind-eng-t20-series")) {
            Match completed = new Match();
            completed.setId("ind-eng-t20-series");
            completed.setTitle("India vs England • Champions Clash");
            completed.setFormat("T20");
            completed.setOversLimit(20);
            completed.setVenue("Wankhede Stadium, Mumbai");
            completed.setStatus(Match.MatchStatus.COMPLETED);
            completed.setTeamA(ind);
            completed.setTeamB(eng);
            completed.setCurrentInningsNumber(2);
            completed.setNextSeq(1);
            completed.setTossInfo("England won the toss and elected to field");
            completed.setResultSummary("India won by 18 runs");
            completed.setStartedAt(Instant.now().minusSeconds(14400));
            completed.setUpdatedAt(Instant.now().minusSeconds(3600));
            matchRepository.save(completed);

            Innings inn1 = new Innings();
            inn1.setMatch(completed);
            inn1.setInningsNumber(1);
            inn1.setBattingTeam(ind);
            inn1.setBowlingTeam(eng);
            inn1.setTotalRuns(194);
            inn1.setWickets(5);
            inn1.setLegalBalls(120);
            inn1.setExtras(11);
            inn1.setWides(6);
            inn1.setNoBalls(2);
            inn1.setLegByes(3);
            inn1.setCompleted(true);
            inningsRepository.save(inn1);

            Innings inn2 = new Innings();
            inn2.setMatch(completed);
            inn2.setInningsNumber(2);
            inn2.setBattingTeam(eng);
            inn2.setBowlingTeam(ind);
            inn2.setTotalRuns(176);
            inn2.setWickets(8);
            inn2.setLegalBalls(120);
            inn2.setExtras(8);
            inn2.setWides(5);
            inn2.setLegByes(3);
            inn2.setTargetRuns(195);
            inn2.setCompleted(true);
            inningsRepository.save(inn2);
        }
    }

    private Team ensureTeam(TeamRepository repo, String code, String name, String shortName,
                            String primaryColor, String secondaryColor, String flagEmoji) {
        return repo.findByCodeIgnoreCase(code).orElseGet(() -> {
            Team team = new Team();
            team.setCode(code);
            team.setName(name);
            team.setShortName(shortName);
            team.setPrimaryColor(primaryColor);
            team.setSecondaryColor(secondaryColor);
            team.setFlagEmoji(flagEmoji);
            return repo.save(team);
        });
    }

    private void ensureSquad(PlayerRepository repo, Team team, List<PlayerSeed> seeds) {
        if (!repo.findByTeamIdOrderByBattingOrderAsc(team.getId()).isEmpty()) {
            return;
        }
        for (PlayerSeed s : seeds) {
            Player p = new Player();
            p.setTeam(team);
            p.setName(s.name());
            p.setRole(s.role());
            p.setBattingStyle(s.battingStyle());
            p.setBowlingStyle(s.bowlingStyle());
            p.setJerseyNumber(s.jersey());
            p.setBattingOrder(s.order());
            repo.save(p);
        }
    }

    private record PlayerSeed(String name, Player.PlayerRole role, String battingStyle,
                              String bowlingStyle, int jersey, int order) {}
}
