const { admin, db, auth, MAIN_USER_UID } = require('./config');

// --- CONFIGURATION ---
const TICK_PRICE = 200;
const POOL_AMT = (TICK_PRICE * 0.10) * 0.50; // ₹10.00 pool per booking
const DISTRIBUTION = [25, 20, 15, 12, 10, 8, 5, 2, 2, 1];

// --- REALISTIC INDIAN NAMES ---
const FIRST_NAMES = [
    "Aarav", "Vivaan", "Aditya", "Vihaan", "Arjun", "Sai", "Ishaan", "Ayaan", "Ananya", "Diya",
    "Saanvi", "Aditi", "Myra", "Anvi", "Prisha", "Riya", "Rahul", "Sneha", "Amit", "Priya"
];
const LAST_NAMES = [
    "Sharma", "Verma", "Gupta", "Malhotra", "Iyer", "Nair", "Reddy", "Patel", "Singh", "Deshmukh"
];

// --- GLOBAL TRACKERS ---
let batch = db.batch();
let opCount = 0;
let manojTotalEarned = 0;

// --- HELPER FUNCTIONS ---
function getRandomName() {
    const f = FIRST_NAMES[Math.floor(Math.random() * FIRST_NAMES.length)];
    const l = LAST_NAMES[Math.floor(Math.random() * LAST_NAMES.length)];
    return `${f} ${l}`;
}

async function commitBatch() {
    if (opCount > 0) {
        await batch.commit();
        batch = db.batch();
        opCount = 0;
    }
}

/**
 * CORE FUNCTION: Creates Auth + Firestore + Wallet together.
 */
async function createEntity(uid, role, name, phone, referredBy, depthFromManoj = -999) {
    // 1. Create Auth User (Delete first to ensure fresh data)
    try {
        await auth.deleteUser(uid).catch(() => {});
        await auth.createUser({
            uid: uid,
            phoneNumber: phone,
            displayName: name
        });
        process.stdout.write(`+`); // Visual progress indicator
    } catch (e) {
        if (e.code !== 'auth/phone-number-already-exists') {
            console.error(`Auth Error (${uid}): ${e.message}`);
        }
    }

    // 2. Create Firestore User Profile
    const userDoc = {
        uid: uid,
        name: name,
        phone: phone,
        role: role,             // 'admin', 'owner', 'user'
        referredBy: referredBy, // Links the MLM chain
        isActive: true,
        isVerified: true,
        createdAt: admin.firestore.FieldValue.serverTimestamp()
    };

    // Add to batch
    batch.set(db.collection('users').doc(uid), userDoc);

    // 3. Create Wallet
    batch.set(db.collection('wallets').doc(uid), {
        userId: uid,
        balance: role === 'user' ? 1000.0 : 0.0,
        totalEarned: 0.0
    });

    opCount += 2;
    if (opCount > 400) await commitBatch();

    // 4. If this is a Downline User, Create a Mock Booking to generate Commission
    if (role === 'user' && depthFromManoj > 0) {
        await processBooking(uid, depthFromManoj);
    }
}

/**
 * Creates a fake booking for the user, which triggers a commission for Manoj.
 */
async function processBooking(uid, depth) {
    const bid = `bk-${uid}`;

    // Create Booking
    batch.set(db.collection('bookings').doc(bid), {
        bookingId: bid,
        userUid: uid,
        showId: "show-mock-1",
        referralCodeUsed: "MANOJ-2025",
        amount: TICK_PRICE,
        status: "confirmed",
        createdAt: admin.firestore.FieldValue.serverTimestamp()
    });

    // Calculate Commission for Manoj
    if (depth <= 10) {
        const reward = (POOL_AMT * DISTRIBUTION[depth - 1]) / 100;
        manojTotalEarned += reward;

        // Create MLM Transaction
        batch.set(db.collection('mlm_transactions').doc(`mlm-${bid}`), {
            mlmTxnId: `mlm-${bid}`,
            fromUser: uid,
            toUser: MAIN_USER_UID,
            level: depth,
            amount: reward,
            bookingId: bid,
            timestamp: admin.firestore.Timestamp.now(),
            // Ensure metadata exists to prevent crash
            metadata: { basePrice: TICK_PRICE, serviceFee: 20.0 }
        });
    }

    opCount += 2;
    if (opCount > 400) await commitBatch();
}

async function startMasterSeed() {
    console.log("🚀 STARTING MASTER SEED...");
    console.log("------------------------------------------------");

    // --- 1. ADMIN ---
    console.log("Creating System Admin...");
    await createEntity("admin-01", "admin", "Vikram Malhotra", "+911111111111", "system");

    // --- 2. THEATRE OWNERS ---
    console.log("Creating Theatre Owners...");
    const cities = ["Bengaluru", "Mumbai", "Delhi", "Chennai", "Hyderabad"];
    for (const city of cities) {
        // Create 2 owners per city
        for (let i = 0; i < 2; i++) {
            const uid = `owner-${city.toLowerCase()}-${i}`;
            const name = getRandomName();
            const phone = `+9122222${cities.indexOf(city)}${i.toString().padStart(2, '0')}`;

            await createEntity(uid, "owner", name, phone, "admin-01");
            console.log(`   -> Created Owner: ${name} (${phone})`);
        }
    }

    // --- 3. UPLINE (Users above Manoj) ---
    console.log("\nCreating Upline Chain...");
    let parentUid = "company-root";
    for (let i = 9; i >= 1; i--) {
        const uid = `upline-${i}`;
        const name = getRandomName();
        // Phone: +91 91111 11101, etc.
        const phone = `+91911111110${i}`;
        await createEntity(uid, "user", name, phone, parentUid, -1);
        parentUid = uid;
    }

    // --- 4. MAIN USER (Manoj) ---
    console.log("\nCreating MAIN USER (Manoj)...");
    const manojName = "Manoj Kumar";
    const manojPhone = "+919876543210";
    await createEntity(MAIN_USER_UID, "user", manojName, manojPhone, parentUid, 0);

    // Create Manoj's Code
    batch.set(db.collection('referralCodes').doc("MANOJ-2025"), {
        code: "MANOJ-2025", ownerUid: MAIN_USER_UID, active: true, usageCount: 0
    });

    // --- 5. BINARY DOWNLINE (The Network) ---
    let currentLevelNodes = [{ uid: MAIN_USER_UID }];

    // Only go 3 levels deep for speed, or 10 for full test
    const MAX_LEVELS = 5;

    for (let level = 1; level <= MAX_LEVELS; level++) {
        const nextLevelNodes = [];
        console.log(`\nSeeding Level ${level}...`);

        for (const parent of currentLevelNodes) {
            // Binary Tree: 2 children per parent
            for (const side of ['A', 'B']) {
                const childUid = `L${level}-${parent.uid}-${side}`;
                const childName = getRandomName();

                // Deterministic Phone Number to avoid collisions
                // Format: +91 [Level-2digits] [Hash-7digits]
                const uniqueSuffix = Math.abs(childUid.split('').reduce((a,b)=>{a=((a<<5)-a)+b.charCodeAt(0);return a&a},0)).toString().slice(0,7).padStart(7,'0');
                const phone = `+91${level.toString().padStart(2,'0')}${uniqueSuffix}`;

                await createEntity(childUid, "user", childName, phone, parent.uid, level);
                nextLevelNodes.push({ uid: childUid });
            }
        }
        currentLevelNodes = nextLevelNodes;
        await commitBatch();
    }

    // Final update for Manoj's wallet
    await db.collection('wallets').doc(MAIN_USER_UID).update({
        balance: 1000.0 + manojTotalEarned,
        totalEarned: manojTotalEarned
    });

    await commitBatch();
    console.log("\n------------------------------------------------");
    console.log(`✅ SEED COMPLETE.`);
    console.log(`Login as Admin:  +91 11111 11111`);
    console.log(`Login as Owner:  +91 22222 000`);
    console.log(`Login as Manoj:  +91 98765 43210`);
    console.log(`Total Commission Generated: ₹${manojTotalEarned.toFixed(2)}`);
    process.exit(0);
}

startMasterSeed();