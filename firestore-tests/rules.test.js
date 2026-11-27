const { assertFails, assertSucceeds, initializeTestEnvironment } = require("@firebase/rules-unit-testing");
const fs = require("fs");

describe("Firestore Security Rules", () => {
  let testEnv;

  before(async () => {
    testEnv = await initializeTestEnvironment({
      projectId: "adeel-pdf-test",
      firestore: {
        rules: fs.readFileSync("../firestore.rules", "utf8"),
      },
    });
  });

  after(async () => {
    await testEnv.cleanup();
  });

  beforeEach(async () => {
    await testEnv.clearFirestore();
  });

  it("allows owner with verified university email to read/write their user doc", async () => {
    const db = testEnv.authenticatedContext("user1", {
      email: "student@student.uol.edu.pk",
      email_verified: true,
    }).firestore();

    await assertSucceeds(db.collection("users").doc("user1").set({ displayName: "Test User" }));
  });

  it("denies user without verified email", async () => {
    const db = testEnv.authenticatedContext("user2", {
      email: "student@student.uol.edu.pk",
      email_verified: false,
    }).firestore();

    await assertFails(db.collection("users").doc("user2").set({ displayName: "Test User" }));
  });

  it("denies user with non-university domain", async () => {
    const db = testEnv.authenticatedContext("user3", {
      email: "user@gmail.com",
      email_verified: true,
    }).firestore();

    await assertFails(db.collection("users").doc("user3").set({ displayName: "Test User" }));
  });
});
