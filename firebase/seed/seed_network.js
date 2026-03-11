const { admin, db, auth, MAIN_USER_UID } = require('./config');

// MLM Distribution Logic
const DISTRIBUTION = [25, 20, 15, 12, 10, 8, 5, 2, 2, 1];
const TICK_PRICE = 200;
const POOL_AMT = (TICK_PRICE * 0.10) * 0.50; // ₹10.00 pool per booking

// Global trackers
const showSeatTracker = {};
let batch = db.batch();
let opCount = 0;
let manojTotalEarned = 0;

async function commitBatch() {
    if (opCount > 0) {
        await batch.commit();
        batch = db.batch();
        opCount = 0;
    }
}

/**
 * Creates User Auth, Profile, Wallet, Booking, and synchronizes Seat Maps.
 */
async function seedStep(uid, referredBy, personalCode, usedCode, cachedShowIds, depthFromManoj) {
    // 1. Auth Account
    try {
        await auth.deleteUser(uid).catch(() => {});
        await auth.createUser({
            uid,
            phoneNumber: `+91${Math.floor(1000000000 + Math.random() * 9000000000)}`,
            displayName: depthFromManoj === 0 ? "Manoj Kumar" : `User ${uid.slice(-4)}`
        });
    } catch(e) {}

    // 2. User Profile & Initial Wallet
    batch.set(db.collection('users').doc(uid), {
        uid, referredBy, name: depthFromManoj === 0 ? "Manoj Kumar" : `User ${uid.slice(-4)}`, isActive: true
    });
    batch.set(db.collection('wallets').doc(uid), {
        userId: uid, balance: 1000.0, totalEarned: 0.0
    });

    // 3. Referral Code
    batch.set(db.collection('referralCodes').doc(personalCode), {
        code: personalCode, ownerUid: uid, active: true, usageCount: depthFromManoj < 10 ? 2 : 0
    });

    // 4. Booking Logic (ONLY for downline users - depth > 0)
    if (depthFromManoj > 0) {
        const showId = cachedShowIds[Math.floor(Math.random() * cachedShowIds.length)];
        const bid = `bk-${uid}`;

        // Organized Seating Tracker
        showSeatTracker[showId] = (showSeatTracker[showId] || 0) + 1;
        const sNum = showSeatTracker[showId];
        const row = String.fromCharCode(65 + Math.floor((sNum - 1) / 8));
        const col = ((sNum - 1) % 8) + 1;
        const seatLabel = `${row}${col}`;

        // SYNC: Parent Show array & counter
        batch.update(db.collection('shows').doc(showId), {
            bookedSeats: admin.firestore.FieldValue.arrayUnion(seatLabel),
            availableSeats: admin.firestore.FieldValue.increment(-1)
        });

        // SYNC: Seats Sub-collection for Gray color
        batch.set(db.collection('shows').doc(showId).collection('seats').doc(seatLabel), {
            status: "sold",
            userUid: uid,
            timestamp: admin.firestore.Timestamp.now()
        });

        // Booking Doc
        batch.set(db.collection('bookings').doc(bid), {
            bookingId: bid, userUid: uid, showId, status: 'confirmed',
            serviceFee: 20.0, referralCodeUsed: usedCode,
            timestamp: admin.firestore.Timestamp.now()
        });

        // 5. Commission Logic for Manoj
        if (depthFromManoj <= 10) {
            const reward = (POOL_AMT * DISTRIBUTION[depthFromManoj - 1]) / 100;
            manojTotalEarned += reward;

            batch.set(db.collection('mlm_transactions').doc(`mlm-${bid}`), {
                mlmTxnId: `mlm-${bid}`,
                fromUser: uid,
                toUser: MAIN_USER_UID,
                level: depthFromManoj,
                amount: reward,
                timestamp: admin.firestore.Timestamp.now()
            });
        }
    }

    opCount += 8;
    if (opCount > 400) await commitBatch();
}

async function startNetwork() {
    console.log("Building Binary Network with synchronized Seat Maps...");
    const showsSnap = await db.collection('shows').limit(20).get();

    if (showsSnap.empty) {
        console.error("No shows found! Run seed_infra.js first.");
        process.exit(1);
    }

    const showIds = showsSnap.docs.map(d => d.id);

    // Setup Upline
    let parentUid = "company-root";
    let parentCode = "ROOT-CODE";
    for (let i = 9; i >= 1; i--) {
        const uid = `upline-${i}`;
        const code = `CODE-${uid}`;
        await seedStep(uid, parentUid, code, parentCode, showIds, -1);
        parentUid = uid; parentCode = code;
    }

    // Setup Manoj
    const manojCode = "MANOJ-2025";
    await seedStep(MAIN_USER_UID, parentUid, manojCode, parentCode, showIds, 0);

    // Build Binary Downline
    let currentLevelNodes = [{ uid: MAIN_USER_UID, code: manojCode }];
    for (let level = 1; level <= 10; level++) {
        const nextLevelNodes = [];
        process.stdout.write(`Seeding Level ${level}... `);

        for (const parent of currentLevelNodes) {
            for (const side of ['A', 'B']) {
                const childUid = `L${level}-${parent.uid}-${side}`;
                const childCode = `CODE-${childUid}`;
                await seedStep(childUid, parent.uid, childCode, parent.code, showIds, level);
                nextLevelNodes.push({ uid: childUid, code: childCode });
            }
        }
        currentLevelNodes = nextLevelNodes;
        console.log("Done.");
        await commitBatch();
    }

    // Final Wallet Update for Manoj
    console.log("Syncing Manoj's final wallet balance...");
    await db.collection('wallets').doc(MAIN_USER_UID).update({
        balance: 1000.0 + manojTotalEarned,
        totalEarned: manojTotalEarned
    });

    await commitBatch();
    console.log(`\nMASTER SEED COMPLETE.`);
    console.log(`Manoj Total Earned: ₹${manojTotalEarned.toFixed(2)}`);
    process.exit(0);
}

startNetwork();