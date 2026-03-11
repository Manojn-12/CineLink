const admin = require('firebase-admin');

process.env.FIRESTORE_EMULATOR_HOST = '127.0.0.1:8086';
admin.initializeApp({ projectId: "cinelink-dev-2ef0d" });
const db = admin.firestore();

const MAIN_USER_UID = "user-main";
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
    { movieId: "m10", title: "Toxic", genres: ["Crime"], certification: "A", languages: ["Kannada"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/2/24/Leo_film_poster.jpg" },
    { movieId: "m11", title: "Fateh", genres: ["Action"], certification: "UA", languages: ["Hindi"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/8/84/Kantara_poster.jpeg" },
    { movieId: "m12", title: "Ramayana", genres: ["Epic"], certification: "UA", languages: ["Hindi"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/d/d7/RRR_Poster.jpg" },
    { movieId: "m13", title: "Spirit", genres: ["Action"], certification: "A", languages: ["Telugu"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/9/93/Vikram_2022_poster.jpg" },
    { movieId: "m14", title: "Coolie", genres: ["Action"], certification: "UA", languages: ["Tamil"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/c/cb/Jailer_2023_Tamil_film_poster.jpg" },
    { movieId: "m15", title: "Joker 2", genres: ["Drama"], certification: "A", languages: ["English"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/4/4a/Oppenheimer_%28film%29.jpg" },
    { movieId: "m16", title: "Animal Park", genres: ["Action"], certification: "A", languages: ["Hindi"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/9/90/Animal_%282023_film%29_poster.jpg" },
    { movieId: "m17", title: "KGF 3", genres: ["Action"], certification: "UA", languages: ["Kannada"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/d/d0/K.G.F_Chapter_2.jpg" },
    { movieId: "m18", title: "Kantara 2", genres: ["Folklore"], certification: "UA", languages: ["Kannada"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/8/84/Kantara_poster.jpeg" },
    { movieId: "m19", title: "Vishwambhara", genres: ["Fantasy"], certification: "UA", languages: ["Telugu"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/d/d7/RRR_Poster.jpg" },
    { movieId: "m20", title: "Mufasa", genres: ["Animation"], certification: "U", languages: ["English", "Hindi"], posterUrl: "https://upload.wikimedia.org/wikipedia/en/4/4a/Oppenheimer_%28film%29.jpg" }
];

let cachedShowIds = [];
const showSeatTracker = {};
let batch = db.batch();
let opCount = 0;

async function commitBatch() {
    if (opCount > 0) {
        await batch.commit();
        batch = db.batch();
        opCount = 0;
    }
}

async function masterSeed() {
    console.log("Starting Perfect UI-Synced Seed...");

    // 1. Admin Settings
    batch.set(db.collection('admin_settings').doc('global'), {
        settingId: "global", serviceFeePercent: 10.0, referralPoolPercent: 50.0,
        referralDistribution: [25.0, 20.0, 15.0, 12.0, 10.0, 8.0, 5.0, 2.0, 2.0, 1.0],
        updatedAt: admin.firestore.Timestamp.now()
    });

    // 2. Theatres & Movies & Shows
    for (const city of CITIES) {
        for (let i = 0; i < 5; i++) {
            const tid = `theatre-${city.toLowerCase()}-${i}`;
            batch.set(db.collection('theatres').doc(tid), {
                theatreId: tid, name: `${CHAINS[i]} ${city}`, ownerUid: `owner-${tid}`,
                // DUAL MAPPING: Put city at root for query and in address for model
                city: city,
                address: { city: city, state: "India", street: "Main Road" },
                approved: true, isActive: true, createdAt: admin.firestore.Timestamp.now()
            });

            for (const movie of MOVIES) {
                const showId = `show-${movie.movieId}-${tid}`;
                batch.set(db.collection('shows').doc(showId), {
                    showId, movieId: movie.movieId, movieTitle: movie.title, theatreId: tid,
                    theatreName: `${CHAINS[i]} ${city}`, language: movie.languages[0],
                    basePrice: 200.0, availableSeats: 80, isActive: true,
                    datetime: admin.firestore.Timestamp.now(),
                    // EXPLICIT LAYOUT: Matches UI expectations
                    seatLayout: { rows: 10, columns: 8 },
                    bookedSeats: []
                });
                batch.set(db.collection('movies').doc(movie.movieId), { ...movie, isActive: true });
                cachedShowIds.push(showId);
                showSeatTracker[showId] = 0;
                opCount += 3;
            }
        }
    }
    await commitBatch();

    // 3. Referral Network & Financial History
    let parentCode = null; let parentUid = "company-root";
    for (let i = 1; i <= 9; i++) {
        const uid = `upline-${i}`;
        const code = `UP-CODE-${i}`;
        await seedStep(uid, parentUid, code, parentCode);
        parentCode = code; parentUid = uid;
    }

    const manojCode = "MANOJ-2025";
    await seedStep(MAIN_USER_UID, parentUid, manojCode, parentCode);

    let currentParents = [{ uid: MAIN_USER_UID, code: manojCode }];
    for (let level = 1; level <= 10; level++) {
        const nextGen = [];
        console.log(`Processing Downline Level ${level}...`);
        for (const parent of currentParents) {
            for (const side of ['A', 'B']) {
                const uid = `downline-L${level}-${parent.uid}-${side}`;
                const code = `CODE-${uid}`;
                await seedStep(uid, parent.uid, code, parent.code);
                nextGen.push({ uid, code });
            }
        }
        currentParents = nextGen;
        await commitBatch();
    }

    await commitBatch();
    console.log("Master Seed Complete. Refresh your App.");
    process.exit(0);
}

async function seedStep(uid, referredBy, personalCode, usedCode) {
    batch.set(db.collection('users').doc(uid), {
            uid, referredBy, name: `User ${uid.slice(-4)}`, role: "user", isActive: true, walletBalance: 1000.0
        });
        batch.set(db.collection('wallets').doc(uid), {
            walletId: uid, userId: uid, balance: 1000.0, totalEarned: 0.0, currency: "INR"
        });
        batch.set(db.collection('referralCodes').doc(personalCode), {
            codeId: personalCode, code: personalCode, ownerUid: uid, active: true, usageCount: 0
        });

        const showId = cachedShowIds[Math.floor(Math.random() * cachedShowIds.length)];
            const bid = `bk-${uid}`;

            showSeatTracker[showId] = (showSeatTracker[showId] || 0) + 1;
            const sNum = showSeatTracker[showId];

            const row = String.fromCharCode(65 + Math.floor((sNum - 1) / 8));
            const col = ((sNum - 1) % 8) + 1;
            const seatLabel = `${row}${col}`;

            // 1. Update PARENT Show (Matches Show.kt bookedSeats list)
            batch.update(db.collection('shows').doc(showId), {
                bookedSeats: admin.firestore.FieldValue.arrayUnion(seatLabel),
                availableSeats: admin.firestore.FieldValue.increment(-1)
            });

            // 2. Create SUBCOLLECTION doc (Matches SeatSelectionScreen listener)
            // Path: shows/{showId}/seats/{seatLabel}
            batch.set(db.collection('shows').doc(showId).collection('seats').doc(seatLabel), {
                status: "sold",
                userUid: uid,
                timestamp: admin.firestore.Timestamp.now()
            });

            // 3. Create Booking (Matches Booking.kt)
            batch.set(db.collection('bookings').doc(bid), {
                bookingId: bid,
                userUid: uid,
                showId: showId,
                seats: [{ seatId: seatLabel, type: "regular", price: 200.0 }],
                referralCodeUsed: usedCode,
                totalAmount: 220.0,
                statusString: "confirmed",
                timestamp: admin.firestore.Timestamp.now()
            });

    // 5. Commission Logic (matches your Audit/Wallet expectations)
    if (usedCode && referredBy !== "company-root") {
        batch.update(db.collection('referralCodes').doc(usedCode), {
            usageCount: admin.firestore.FieldValue.increment(1)
        });

        const reward = 20.0;
        batch.set(db.collection('wallet_transactions').doc(`txn-${bid}`), {
            walletOwner: referredBy, amount: reward, typeString: "credit",
            description: `Network Reward from ${uid.split('-').pop()}`,
            source: "referral_level_1", timestamp: admin.firestore.Timestamp.now()
        });

        batch.set(db.collection('mlm_transactions').doc(`mlm-${bid}`), {
            mlmTxnId: `mlm-${bid}`, fromUser: uid, toUser: referredBy, level: 1,
            amount: reward, timestamp: admin.firestore.Timestamp.now()
        });

        batch.update(db.collection('wallets').doc(referredBy), {
            balance: admin.firestore.FieldValue.increment(reward),
            totalEarned: admin.firestore.FieldValue.increment(reward)
        });
    }

    opCount += 8;
    if (opCount > 400) await commitBatch();
}

masterSeed();