const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const TOURNAMENT_ID = "tourney_1";
const TEAM_HOME_ID = "team_home";
const TEAM_AWAY_ID = "team_away";
const PLAYER_ID = "player_1";
const MATCH_ID = "match_1";
const EVENT_ID = "event_1";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tournaments").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tournaments").doc(TOURNAMENT_ID).set({
      userId: ALICE_UID,
      name: "Copa Hack",
      season: "2026",
      venue: "Arena",
      winPoints: 3,
      drawPoints: 1,
      lossPoints: 0,
      maxPlayersPerTeam: 12,
      status: "ACTIVE",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice tournament data", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tournaments").doc(TOURNAMENT_ID).set({
      userId: ALICE_UID,
      name: "Copa Apertura",
      season: "2026",
      venue: "Polideportivo",
      winPoints: 3,
      drawPoints: 1,
      lossPoints: 0,
      maxPlayersPerTeam: 12,
      status: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tournaments").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tournaments").doc(TOURNAMENT_ID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("tournaments").doc(TOURNAMENT_ID).update({
      name: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tournaments").doc(TOURNAMENT_ID).delete());
});

test("Owner CRUD & validation bounds: Tournament, Teams, Players, Matches, MatchEvents", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const base = aliceDb.collection("users").doc(ALICE_UID).collection("tournaments").doc(TOURNAMENT_ID);
  const created = pastDate(10000);

  // 1. Create tournament
  await assertSucceeds(
    base.set({
      userId: ALICE_UID,
      name: "Copa Nocturna",
      season: "2026-I",
      venue: "Coliseo Central",
      winPoints: 3,
      drawPoints: 1,
      lossPoints: 0,
      maxPlayersPerTeam: 12,
      status: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject ghost field `id` on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tournaments").doc("t_bad").set({
      id: "t_bad",
      userId: ALICE_UID,
      name: "Ghost Field",
      season: "2026",
      venue: "",
      winPoints: 3,
      drawPoints: 1,
      lossPoints: 0,
      maxPlayersPerTeam: 12,
      status: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tournaments").doc("t_future").set({
      userId: ALICE_UID,
      name: "Future",
      season: "2026",
      venue: "",
      winPoints: 3,
      drawPoints: 1,
      lossPoints: 0,
      maxPlayersPerTeam: 12,
      status: "ACTIVE",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // 2. Create two teams
  await assertSucceeds(
    base.collection("teams").doc(TEAM_HOME_ID).set({
      userId: ALICE_UID,
      tournamentId: TOURNAMENT_ID,
      name: "Atletico Norte",
      shortName: "ATN",
      coachName: "Carlos Ruiz",
      colorHex: "#0E7C5B",
      crestBase64: "",
      maxPlayers: 12,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    base.collection("teams").doc(TEAM_AWAY_ID).set({
      userId: ALICE_UID,
      tournamentId: TOURNAMENT_ID,
      name: "Real Sur",
      shortName: "RSU",
      coachName: "Ana Gomez",
      colorHex: "#D97706",
      crestBase64: "",
      maxPlayers: 14,
      createdAt: created,
      updatedAt: created,
    })
  );
  // Reject invalid maxPlayers (< 5 or > 30)
  await assertFails(
    base.collection("teams").doc("team_bad_max").set({
      userId: ALICE_UID,
      tournamentId: TOURNAMENT_ID,
      name: "Mini Team",
      shortName: "MIN",
      coachName: "",
      colorHex: "#0E7C5B",
      crestBase64: "",
      maxPlayers: 2,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    base.collection("teams").doc(TEAM_HOME_ID).update({
      maxPlayers: 15,
      crestBase64: "AQIDBA==",
      updatedAt: pastDate(4000),
    })
  );

  // 3. Create player with birthDate and nationalId & manage suspension
  await assertSucceeds(
    base.collection("players").doc(PLAYER_ID).set({
      userId: ALICE_UID,
      tournamentId: TOURNAMENT_ID,
      teamId: TEAM_HOME_ID,
      name: "Mateo Silva",
      jerseyNumber: 10,
      position: "ALA",
      captain: true,
      birthDate: "14/05/2017",
      nationalId: "5.432.198",
      suspendedMatches: 0,
      suspensionReason: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    base.collection("players").doc(PLAYER_ID).update({
      birthDate: "15/05/2017",
      nationalId: "5432198",
      suspendedMatches: 2,
      suspensionReason: "Tarjeta roja directa",
      updatedAt: pastDate(3500),
    })
  );
  await assertFails(
    base.collection("players").doc(PLAYER_ID).update({
      birthDate: "1234567890123456",
      updatedAt: pastDate(3450),
    })
  );
  await assertFails(
    base.collection("players").doc(PLAYER_ID).update({
      nationalId: "12345678901234567890123456",
      updatedAt: pastDate(3420),
    })
  );
  await assertFails(
    base.collection("players").doc(PLAYER_ID).update({
      suspendedMatches: 25,
      updatedAt: pastDate(3400),
    })
  );

  // Reject invalid jerseyNumber or missing parent team
  await assertFails(
    base.collection("players").doc("p_bad").set({
      userId: ALICE_UID,
      tournamentId: TOURNAMENT_ID,
      teamId: "missing_team",
      name: "Orphan Player",
      jerseyNumber: 7,
      position: "ALA",
      captain: false,
      suspendedMatches: 0,
      suspensionReason: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // 4. Create match
  await assertSucceeds(
    base.collection("matches").doc(MATCH_ID).set({
      userId: ALICE_UID,
      tournamentId: TOURNAMENT_ID,
      matchday: 1,
      stageLabel: "Jornada 1",
      homeTeamId: TEAM_HOME_ID,
      awayTeamId: TEAM_AWAY_ID,
      homeTeamName: "Atletico Norte",
      awayTeamName: "Real Sur",
      venue: "Cancha 1",
      refereeName: "Luis Perez",
      scheduledMillis: Date.now(),
      status: "EN_JUEGO",
      homeGoals: 0,
      awayGoals: 0,
      homeFouls: 0,
      awayFouls: 0,
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // 5. Log match event & update score while EN_JUEGO
  await assertSucceeds(
    base.collection("matchEvents").doc(EVENT_ID).set({
      userId: ALICE_UID,
      tournamentId: TOURNAMENT_ID,
      matchId: MATCH_ID,
      teamId: TEAM_HOME_ID,
      playerId: PLAYER_ID,
      playerName: "Mateo Silva",
      jerseyNumber: 10,
      eventType: "GOL",
      minute: 12,
      ownGoal: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    base.collection("matches").doc(MATCH_ID).update({
      homeGoals: 1,
      homeFouls: 2,
      updatedAt: pastDate(1000),
    })
  );

  // 6. Finalize match (terminal state lock)
  await assertSucceeds(
    base.collection("matches").doc(MATCH_ID).update({
      status: "FINALIZADO",
      updatedAt: pastDate(500),
    })
  );

  // Subsequent updates and new events on FINALIZADO match must fail
  await assertFails(
    base.collection("matches").doc(MATCH_ID).update({
      homeGoals: 5,
      updatedAt: pastDate(100),
    })
  );
  await assertFails(
    base.collection("matchEvents").doc("event_after_finish").set({
      userId: ALICE_UID,
      tournamentId: TOURNAMENT_ID,
      matchId: MATCH_ID,
      teamId: TEAM_HOME_ID,
      playerId: PLAYER_ID,
      playerName: "Mateo Silva",
      jerseyNumber: 10,
      eventType: "GOL",
      minute: 39,
      ownGoal: false,
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // List queries succeed on user-scoped subcollections
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("tournaments").get());
  await assertSucceeds(base.collection("teams").get());
  await assertSucceeds(base.collection("players").get());
  await assertSucceeds(base.collection("matches").get());
  await assertSucceeds(base.collection("matchEvents").get());

  // 7. User branding / custom app logo CRUD & isolation
  const aliceUserDoc = aliceDb.collection("users").doc(ALICE_UID);
  const bobUserDoc = testEnv.authenticatedContext(BOB_UID).firestore().collection("users").doc(ALICE_UID);
  const unauthUserDoc = testEnv.unauthenticatedContext().firestore().collection("users").doc(ALICE_UID);

  await assertFails(unauthUserDoc.get());
  await assertFails(bobUserDoc.get());
  await assertSucceeds(
    aliceUserDoc.set({
      userId: ALICE_UID,
      appLogoBase64: "AQIDBA==",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceUserDoc.update({
      appName: "Copa Futsal Juvenil",
      appLogoBase64: "",
      updatedAt: pastDate(50),
    })
  );
  await assertFails(
    aliceUserDoc.update({
      appName: "A",
      updatedAt: pastDate(40),
    })
  );
  await assertFails(
    aliceUserDoc.update({
      appName: "NombreDeAplicacionQueSuperaLosTreintaCaracteres",
      updatedAt: pastDate(35),
    })
  );
  await assertFails(
    bobUserDoc.update({
      appLogoBase64: "HACKED",
      updatedAt: pastDate(25),
    })
  );
});

test("Multi-category tournament support: valid and invalid categories & team/match category labels", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const multiDoc = aliceDb.collection("users").doc(ALICE_UID).collection("tournaments").doc("tourney_multi");

  // Create tournament with multiple categories
  await assertSucceeds(
    multiDoc.set({
      userId: ALICE_UID,
      name: "Copa Regional",
      season: "2026",
      venue: "Coliseo",
      winPoints: 3,
      drawPoints: 1,
      lossPoints: 0,
      maxPlayersPerTeam: 12,
      categories: ["Sub 9", "Sub 11", "Femenino"],
      status: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Update categories list
  await assertSucceeds(
    multiDoc.update({
      categories: ["Sub 9", "Sub 11", "Sub 13", "Femenino"],
      updatedAt: pastDate(5000),
    })
  );

  // Reject empty categories array or empty category string
  await assertFails(
    multiDoc.update({
      categories: [],
      updatedAt: pastDate(4000),
    })
  );
  await assertFails(
    multiDoc.update({
      categories: [""],
      updatedAt: pastDate(3000),
    })
  );

  // Create teams in specific category and switch category
  await assertSucceeds(
    multiDoc.collection("teams").doc("t_sub11_a").set({
      userId: ALICE_UID,
      tournamentId: "tourney_multi",
      name: "Tigres Sub 11",
      shortName: "T11",
      coachName: "DT 1",
      colorHex: "#0E7C5B",
      crestBase64: "",
      maxPlayers: 12,
      category: "Sub 11",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    multiDoc.collection("teams").doc("t_sub11_b").set({
      userId: ALICE_UID,
      tournamentId: "tourney_multi",
      name: "Halcones Sub 11",
      shortName: "H11",
      coachName: "DT 2",
      colorHex: "#2563EB",
      crestBase64: "",
      maxPlayers: 12,
      category: "Sub 11",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid category (> 30 chars or empty)
  await assertFails(
    multiDoc.collection("teams").doc("t_sub11_a").update({
      category: "",
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(
    multiDoc.collection("teams").doc("t_sub11_a").update({
      category: "CategoriaConUnNombreDemasiadoLargo12345",
      updatedAt: pastDate(2000),
    })
  );

  // Create match tagged with category
  await assertSucceeds(
    multiDoc.collection("matches").doc("m_sub11_1").set({
      userId: ALICE_UID,
      tournamentId: "tourney_multi",
      matchday: 1,
      stageLabel: "Jornada 1",
      category: "Sub 11",
      homeTeamId: "t_sub11_a",
      awayTeamId: "t_sub11_b",
      homeTeamName: "Tigres Sub 11",
      awayTeamName: "Halcones Sub 11",
      venue: "Cancha 2",
      refereeName: "Arbitro",
      scheduledMillis: Date.now(),
      status: "PROGRAMADO",
      homeGoals: 0,
      awayGoals: 0,
      homeFouls: 0,
      awayFouls: 0,
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Tournament formats, team groups, and playoff match phases enforce valid enums", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const fmtDoc = aliceDb.collection("users").doc(ALICE_UID).collection("tournaments").doc("tourney_groups");

  await assertSucceeds(
    fmtDoc.set({
      userId: ALICE_UID,
      name: "Copa 2 Grupos",
      season: "2026",
      venue: "Coliseo",
      winPoints: 3,
      drawPoints: 1,
      lossPoints: 0,
      maxPlayersPerTeam: 12,
      categories: ["Sub 9"],
      format: "TWO_GROUPS_1_ROUND_SEMI",
      status: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    fmtDoc.update({
      format: "TWO_GROUPS_2_ROUNDS_SEMI",
      updatedAt: pastDate(5000),
    })
  );

  await assertFails(
    fmtDoc.update({
      format: "INVALID_FORMAT",
      updatedAt: pastDate(4000),
    })
  );

  await assertSucceeds(
    fmtDoc.collection("teams").doc("team_a1").set({
      userId: ALICE_UID,
      tournamentId: "tourney_groups",
      name: "Equipo A1",
      shortName: "EA1",
      coachName: "",
      colorHex: "#0E7C5B",
      crestBase64: "",
      maxPlayers: 12,
      category: "Sub 9",
      group: "A",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    fmtDoc.collection("teams").doc("team_b2").set({
      userId: ALICE_UID,
      tournamentId: "tourney_groups",
      name: "Equipo B2",
      shortName: "EB2",
      coachName: "",
      colorHex: "#2563EB",
      crestBase64: "",
      maxPlayers: 12,
      category: "Sub 9",
      group: "B",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    fmtDoc.collection("teams").doc("team_a1").update({
      group: "C",
      updatedAt: pastDate(2000),
    })
  );

  await assertSucceeds(
    fmtDoc.collection("matches").doc("sf_1").set({
      userId: ALICE_UID,
      tournamentId: "tourney_groups",
      matchday: 4,
      stageLabel: "Semifinal 1 (1°A vs 2°B)",
      category: "Sub 9",
      group: "",
      phase: "SEMIFINAL",
      homeTeamId: "team_a1",
      awayTeamId: "team_b2",
      homeTeamName: "Equipo A1",
      awayTeamName: "Equipo B2",
      venue: "Coliseo",
      refereeName: "",
      scheduledMillis: Date.now(),
      status: "PROGRAMADO",
      homeGoals: 0,
      awayGoals: 0,
      homeFouls: 0,
      awayFouls: 0,
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    fmtDoc.collection("matches").doc("sf_bad").set({
      userId: ALICE_UID,
      tournamentId: "tourney_groups",
      matchday: 4,
      stageLabel: "Semifinal",
      category: "Sub 9",
      group: "Z",
      phase: "SEMIFINAL",
      homeTeamId: "team_a1",
      awayTeamId: "team_b2",
      homeTeamName: "Equipo A1",
      awayTeamName: "Equipo B2",
      venue: "Coliseo",
      refereeName: "",
      scheduledMillis: Date.now(),
      status: "PROGRAMADO",
      homeGoals: 0,
      awayGoals: 0,
      homeFouls: 0,
      awayFouls: 0,
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Guest invite link grants read-only access to guests while blocking all guest writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = pastDate(10000);
  const inviteCode = "FHG7K2M9";

  // Setup Alice tournament, team, player, match
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      appName: "FUTSALHG",
      appLogoBase64: "",
      guestAccessEnabled: true,
      guestInviteCode: inviteCode,
      guestDownloadUrl: "https://futsalhg.app/descarga/futsalhg.apk",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("guestInvites").doc(inviteCode).set({
      adminUid: ALICE_UID,
      inviteCode,
      appName: "FUTSALHG",
      downloadUrl: "https://futsalhg.app/descarga/futsalhg.apk",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  const tourneyRef = aliceDb.collection("users").doc(ALICE_UID).collection("tournaments").doc(TOURNAMENT_ID);
  await assertSucceeds(
    tourneyRef.set({
      userId: ALICE_UID,
      name: "Copa Invitados",
      season: "2026",
      venue: "Coliseo",
      winPoints: 3,
      drawPoints: 1,
      lossPoints: 0,
      maxPlayersPerTeam: 12,
      status: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    tourneyRef.collection("teams").doc(TEAM_HOME_ID).set({
      userId: ALICE_UID,
      tournamentId: TOURNAMENT_ID,
      name: "Tigres",
      shortName: "TIG",
      coachName: "DT",
      colorHex: "#0E7C5B",
      crestBase64: "",
      maxPlayers: 12,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Unauthenticated users remain denied even on guestInvites
  await assertFails(unauthDb.collection("guestInvites").doc(inviteCode).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());

  // Listing all guestInvites is forbidden
  await assertFails(bobDb.collection("guestInvites").get());

  // Signed-in guest (Bob) can resolve the invite & read tournaments/teams in read-only mode
  await assertSucceeds(bobDb.collection("guestInvites").doc(inviteCode).get());
  await assertSucceeds(bobDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(bobDb.collection("users").doc(ALICE_UID).collection("tournaments").get());
  await assertSucceeds(bobDb.collection("users").doc(ALICE_UID).collection("tournaments").doc(TOURNAMENT_ID).collection("teams").get());

  // Bob CANNOT upload, edit, or delete anything (only admin Alice can write)
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("tournaments").doc("t_guest_hack").set({
      userId: ALICE_UID,
      name: "Hack",
      season: "2026",
      venue: "",
      winPoints: 3,
      drawPoints: 1,
      lossPoints: 0,
      maxPlayersPerTeam: 12,
      status: "ACTIVE",
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("tournaments").doc(TOURNAMENT_ID).collection("teams").doc(TEAM_HOME_ID).update({
      name: "Modificado por Invitado",
      updatedAt: pastDate(100),
    })
  );
  await assertFails(
    bobDb.collection("guestInvites").doc(inviteCode).update({
      active: false,
      updatedAt: pastDate(100),
    })
  );

  // When Alice disables guest access, Bob can no longer read Alice's tournament data
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      guestAccessEnabled: false,
      updatedAt: pastDate(50),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tournaments").get());
});

test("Admin-only app background and colors configuration validates hex colors and blocks guest writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);
  const aliceUserRef = aliceDb.collection("users").doc(ALICE_UID);

  // Admin creates branding doc with custom theme, primary, secondary, and background color
  await assertSucceeds(
    aliceUserRef.set({
      userId: ALICE_UID,
      appName: "FUTSALHG",
      appLogoBase64: "",
      guestAccessEnabled: true,
      themeMode: "DARK",
      primaryColorHex: "#1D4ED8",
      secondaryColorHex: "#F59E0B",
      backgroundColorHex: "#0F172A",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Admin can reset backgroundColorHex to empty string (default) and switch mode
  await assertSucceeds(
    aliceUserRef.update({
      themeMode: "LIGHT",
      primaryColorHex: "#DC2626",
      secondaryColorHex: "#10B981",
      backgroundColorHex: "",
      updatedAt: pastDate(5000),
    })
  );

  // Reject invalid themeMode or malformed hex color
  await assertFails(
    aliceUserRef.update({
      themeMode: "NEON",
      updatedAt: pastDate(4000),
    })
  );
  await assertFails(
    aliceUserRef.update({
      primaryColorHex: "azul",
      updatedAt: pastDate(3500),
    })
  );
  await assertFails(
    aliceUserRef.update({
      backgroundColorHex: "#123",
      updatedAt: pastDate(3000),
    })
  );

  // Guest Bob can read Alice's theme (when guestAccessEnabled=true) so the app adopts admin colors/background
  const bobViewAlice = bobDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(bobViewAlice.get());

  // Guest Bob CANNOT modify Alice's app background or colors
  await assertFails(
    bobViewAlice.update({
      backgroundColorHex: "#000000",
      primaryColorHex: "#FF0000",
      updatedAt: pastDate(1000),
    })
  );
});
