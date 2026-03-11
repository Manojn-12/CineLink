const { db } = require('./config');

async function clearDatabase() {
    console.log("Starting full database wipe...");

    // List of all top-level collections in your schema
    const collections = [
        'users',
        'wallets',
        'theatres',
        'movies',
        'shows',
        'referralCodes',
        'bookings',
        'admin_settings',
        'mlm_transactions',
        'wallet_transactions'
    ];

    try {
        for (const collectionName of collections) {
            const collectionRef = db.collection(collectionName);
            // recursiveDelete handles sub-collections like shows/{id}/seats
            await db.recursiveDelete(collectionRef);
            console.log("Cleared collection: " + collectionName);
        }
        console.log("Database wipe successful.");
        process.exit(0);
    } catch (error) {
        console.error("Wipe failed: ", error);
        process.exit(1);
    }
}

clearDatabase();