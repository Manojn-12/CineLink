const { admin, db, auth, MAIN_USER_UID } = require('./config');

// --- CONFIGURATION ---
const TICK_PRICE = 200;
const POOL_AMT = (TICK_PRICE * 0.10) * 0.50; // ₹10.00 pool per booking
const DISTRIBUTION = [25, 20, 15, 12, 10, 8, 5, 2, 2, 1]; // MLM Percentages

// --- DATA POOLS ---
const FIRST_NAMES = [
    "Aarav", "Vivaan", "Aditya", "Vihaan", "Arjun", "Sai", "Ishaan", "Ayaan", "Ananya", "Diya",
    "Saanvi", "Aditi", "Myra", "Anvi", "Prisha", "Riya", "Rahul", "Sneha", "Amit", "Priya"
];
const LAST_NAMES = [
    "Sharma", "Verma", "Gupta", "Malhotra", "Iyer", "Nair", "Reddy", "Patel", "Singh", "Deshmukh"
];
const CITIES = ["Bengaluru", "Mumbai", "Delhi", "Chennai", "Hyderabad"];
const CHAINS = ["PVR", "INOX", "Cinepolis", "Miraj", "Carnival"];

const MOVIES = [
    { movieId: "m1", title: "Deva", genres: ["Action", "Thriller"], certification: "UA", languages: ["Hindi", "Telugu"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/2/29/Deva_2025_film_poster.jpg" },
    { movieId: "m2", title: "War 2", genres: ["Spy", "Action"], certification: "UA", languages: ["Hindi", "Tamil"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/c/c3/Pathaan_film_poster.jpg" },
    { movieId: "m3", title: "Pushpa 2", genres: ["Action", "Drama"], certification: "UA", languages: ["Telugu", "Hindi"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/c/cb/Jailer_2023_Tamil_film_poster.jpg" },
    { movieId: "m4", title: "Avatar 3", genres: ["Sci-Fi"], certification: "UA", languages: ["English", "Hindi"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/5/54/Avatar_The_Way_of_Water_poster.jpg" },
    { movieId: "m5", title: "Raja Saab", genres: ["Horror"], certification: "UA", languages: ["Telugu"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/8/84/Kantara_poster.jpeg" },
    { movieId: "m6", title: "Singham Again", genres: ["Action"], certification: "UA", languages: ["Hindi"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/3/3d/Jawan_film_poster.jpg" },
    { movieId: "m7", title: "Kanguva", genres: ["Fantasy"], certification: "UA", languages: ["Tamil"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/c/cb/Jailer_2023_Tamil_film_poster.jpg" },
    { movieId: "m8", title: "Game Changer", genres: ["Political"], certification: "UA", languages: ["Telugu"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/d/d7/RRR_Poster.jpg" },
    { movieId: "m9", title: "Sky Force", genres: ["War"], certification: "UA", languages: ["Hindi"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/3/3d/Jawan_film_poster.jpg" },
    { movieId: "m10", title: "Toxic", genres: ["Crime"], certification: "A", languages: ["Kannada"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/2/24/Leo_film_poster.jpg" }
];

// --- GLOBAL STATE ---
let batch = db.batch();
let opCount = 0;
let manojTotalEarned = 0;
let createdShowIds = []; // Stores generated Show IDs for booking logic

// --- HELPERS ---
function getRandomName() {
    return `${FIRST_NAMES[Math.floor(Math.random() * FIRST_NAMES.length)]} ${LAST_NAMES[Math.floor(Math.random() * LAST_NAMES.length)]}`;
}

async function commitBatch() {
    if (opCount > 0) {
        await batch.commit();
        batch = db.batch();
        opCount = 0;
    }
}

// ============================================================================
// PHASE 1: INFRASTRUCTURE (Theatres, Movies, Shows)
// ============================================================================
async function seedInfrastructure() {
    console.log("🏗️  Building Infrastructure...");

    // 1. Global Settings
    batch.set(db.collection('admin_settings').doc('global'), {
        settingId: "global",
        serviceFeePercent: 10.0,
        referralPoolPercent: 50.0,
        referralDistribution: DISTRIBUTION,
        updatedAt: admin.firestore.Timestamp.now()
    });

    // 2. Movies
    for (const m of MOVIES) {
        batch.set(db.collection('movies').doc(m.movieId), {
            ...m,
            isActive: true,
            releaseDate: admin.firestore.FieldValue.serverTimestamp()
        });
    }

    // 3. Theatres & Shows
    for (let cIdx = 0; cIdx < CITIES.length; cIdx++) {
        const city = CITIES[cIdx];
        for (let tIdx = 0; tIdx < 5; tIdx++) {
            const chain = CHAINS[tIdx];
            const tid = `theatre-${city.toLowerCase()}-${tIdx}`;
            const ownerUid = `owner-${city.toLowerCase()}-${tIdx}`;

            // Create Theatre
            batch.set(db.collection('theatres').doc(tid), {
                theatreId: tid,
                name: `${chain} Cinemas ${city}`,
                city: city,
                ownerUid: ownerUid,
                address: { street: "Mall Road", city, state: "India" },
                isActive: true,
                facilities: ["Dolby Atmos", "IMAX", "Recliner"]
            });

            // Create 2 Shows per Theatre
            for (let sIdx = 0; sIdx < 2; sIdx++) {
                const showId = `show-${tid}-${sIdx}`;
                const m = MOVIES[Math.floor(Math.random() * MOVIES.length)];

                batch.set(db.collection('shows').doc(showId), {
                    showId, movieId: m.movieId, movieTitle: m.title, theatreId: tid,
                    theatreName: `${chain} Cinemas`, language: m.languages[0],
                    startTime: admin.firestore.Timestamp.fromDate(new Date(Date.now() + 86400000 * (sIdx + 1))),
                    basePrice: TICK_PRICE, availableSeats: 80, bookedSeats: [], isActive: true
                });

                // Initialize Seat Map (Empty)
                for (let r = 0; r < 8; r++) {
                    for (let c = 1; c <= 8; c++) {
                        const row = String.fromCharCode(65 + r);
                        const seatLabel = `${row}${c}`;
                        batch.set(db.collection('shows').doc(showId).collection('seats').doc(seatLabel), {
                            id: seatLabel, row, number: c, status: "available", price: TICK_PRICE
                        });
                        opCount++;
                    }
                }
                createdShowIds.push(showId);
            }
        }
        await commitBatch();
    }
    console.log("✅ Infrastructure Ready.");
}

// ============================================================================
// PHASE 2: USER CREATION LOGIC (Auth + Profile + Wallet + Code)
// ============================================================================

/**
 * Creates a fully functional user with Auth, Profile, Wallet, and Referral Code.
 * If depthFromManoj > 0, it also executes a Booking to generate commission.
 */
async function createEntity(uid, role, name, phone, referredBy, personalCode, parentCode, depthFromManoj = -999) {
    // 1. Firebase Auth (Login Access)
    try {
        await auth.deleteUser(uid).catch(() => {});
        await auth.createUser({
            uid: uid,
            phoneNumber: phone,
            displayName: name
        });
        process.stdout.write(role === 'user' ? '.' : '+');
    } catch (e) { /* Ignore if exists */ }

    // 2. Firestore Profile (Navigation Role)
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
    batch.set(db.collection('users').doc(uid), userDoc);

    // 3. Wallet
    batch.set(db.collection('wallets').doc(uid), {
        userId: uid, balance: role === 'user' ? 1000.0 : 0.0, totalEarned: 0.0
    });

    // 4. Personal Referral Code
    batch.set(db.collection('referralCodes').doc(personalCode), {
        code: personalCode, ownerUid: uid, active: true, usageCount: 0
    });

    opCount += 3;
    if (opCount > 400) await commitBatch();

    // 5. Booking Logic (Only for Downline Users)
    // If this user is in Manoj's downline (Level 1-10), they book a ticket using Parent's Code.
    if (role === 'user' && depthFromManoj > 0) {
        await processBooking(uid, parentCode, depthFromManoj);
    }
}

/**
 * Simulates a booking to trigger MLM Commission for Manoj.
 */
async function processBooking(uid, referralCodeUsed, depth) {
    const showId = createdShowIds[Math.floor(Math.random() * createdShowIds.length)];
    const bid = `bk-${uid}`;

    // Create Booking Doc
    batch.set(db.collection('bookings').doc(bid), {
        bookingId: bid,
        userUid: uid,
        showId: showId,
        referralCodeUsed: referralCodeUsed, // Used Parent's Code
        amount: TICK_PRICE,
        status: "confirmed",
        createdAt: admin.firestore.FieldValue.serverTimestamp()
    });

    // Update Show Seats (Simple decrement)
    batch.update(db.collection('shows').doc(showId), {
        availableSeats: admin.firestore.FieldValue.increment(-1)
    });

    // Increment Usage on Parent's Code
    batch.update(db.collection('referralCodes').doc(referralCodeUsed), {
        usageCount: admin.firestore.FieldValue.increment(1)
    });

    // Calculate MLM Commission for Manoj
    // Logic: Manoj is 'depth' levels above this user.
    if (depth <= 10) {
        const reward = (POOL_AMT * DISTRIBUTION[depth - 1]) / 100;
        manojTotalEarned += reward;

        batch.set(db.collection('mlm_transactions').doc(`mlm-${bid}`), {
            mlmTxnId: `mlm-${bid}`,
            fromUser: uid,
            toUser: MAIN_USER_UID,
            level: depth,
            amount: reward,
            bookingId: bid,
            timestamp: admin.firestore.Timestamp.now(),
            metadata: { basePrice: TICK_PRICE, serviceFee: 20.0 }
        });
    }

    opCount += 4;
    if (opCount > 400) await commitBatch();
}

// ============================================================================
// PHASE 3: MASTER EXECUTION
// ============================================================================
async function startMasterSeed() {
    console.log("🚀 STARTING FULL SYSTEM SEED...");
    console.log("------------------------------------------------");

    // A. Build Infra
    await seedInfrastructure();

    // B. Create Admin
    console.log("👤 Creating System Admin...");
    await createEntity("admin-01", "admin", "Vikram Malhotra", "+911111111111", "system", "ADMIN-01", null);

    // C. Create Theatre Owners
    console.log("👤 Creating Theatre Owners...");
    for (let cIdx = 0; cIdx < CITIES.length; cIdx++) {
        for (let tIdx = 0; tIdx < 5; tIdx++) {
            const city = CITIES[cIdx];
            const uid = `owner-${city.toLowerCase()}-${tIdx}`;
            const name = getRandomName();
            const phone = `+9122222${cIdx}${tIdx.toString().padStart(2, '0')}`;
            await createEntity(uid, "owner", name, phone, "admin-01", `OWN-${uid}`, "ADMIN-01");
        }
    }

    // D. Create Upline (9 Users above Manoj)
    console.log("\n🔗 Creating Upline Chain...");
    let parentUid = "company-root";
    let parentCode = "ROOT-CODE";
    for (let i = 9; i >= 1; i--) {
        const uid = `upline-${i}`;
        const phone = `+91911111110${i}`;
        const code = `CODE-${uid}`;
        await createEntity(uid, "user", getRandomName(), phone, parentUid, code, parentCode, -1);
        parentUid = uid;
        parentCode = code;
    }

    // E. Create Manoj (Main User)
    console.log("\n👤 Creating MAIN USER (Manoj)...");
    const manojCode = "MANOJ-2025";
    await createEntity(MAIN_USER_UID, "user", "Manoj Kumar", "+919876543210", parentUid, manojCode, parentCode, 0);

    // F. Create 10-Level Binary Downline
    console.log("\n🌳 Building 10-Level Binary Network...");
    let currentLevelNodes = [{ uid: MAIN_USER_UID, code: manojCode }];

    // FULL 10 LEVELS
    for (let level = 1; level <= 10; level++) {
        const nextLevelNodes = [];
        process.stdout.write(`\n   L${level}: `);

        for (const parent of currentLevelNodes) {
            for (const side of ['A', 'B']) {
                const childUid = `L${level}-${parent.uid}-${side}`;
                const childCode = `CODE-${childUid}`;
                const childName = getRandomName();

                // Unique Phone Generation
                const uniqueSuffix = Math.abs(childUid.split('').reduce((a,b)=>{a=((a<<5)-a)+b.charCodeAt(0);return a&a},0)).toString().slice(0,7).padStart(7,'0');
                const phone = `+91${level.toString().padStart(2,'0')}${uniqueSuffix}`;

                // Pass parent.code so this child "uses" it for booking
                await createEntity(childUid, "user", childName, phone, parent.uid, childCode, parent.code, level);

                nextLevelNodes.push({ uid: childUid, code: childCode });
            }
        }
        currentLevelNodes = nextLevelNodes;
        await commitBatch();
    }

    // Final Wallet Sync for Manoj
    await db.collection('wallets').doc(MAIN_USER_UID).update({
        balance: 1000.0 + manojTotalEarned,
        totalEarned: manojTotalEarned
    });

    await commitBatch();
    console.log("\n------------------------------------------------");
    console.log(`✅ FULL SYSTEM SEED COMPLETE.`);
    console.log(`   - Admin: +91 11111 11111 (Role: admin)`);
    console.log(`   - Owner: +91 22222 000   (Role: owner)`);
    console.log(`   - Manoj: +91 98765 43210 (Role: user)`);
    console.log(`   - Total MLM Earnings: ₹${manojTotalEarned.toFixed(2)}`);
    process.exit(0);
}

startMasterSeed();