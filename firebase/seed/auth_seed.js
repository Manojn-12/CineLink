const admin = require('firebase-admin');

// Set Auth Emulator Host
process.env.FIREBASE_AUTH_EMULATOR_HOST = '127.0.0.1:9099';

admin.initializeApp({ projectId: "cinelink-dev-2ef0d" });
const auth = admin.auth();

// Professional Indian Name Pool
const FIRST_NAMES = [
    "Aarav", "Vivaan", "Aditya", "Vihaan", "Arjun", "Sai", "Ishaan", "Ayaan", "Ananya", "Diya",
    "Saanvi", "Aditi", "Myra", "Anvi", "Prisha", "Riya", "Rahul", "Sneha", "Amit", "Priya",
    "Vikram", "Kavita", "Sandeep", "Meera", "Rajesh", "Sunita", "Arnav", "Kavya", "Aryan", "Sanya"
];
const LAST_NAMES = [
    "Sharma", "Verma", "Gupta", "Malhotra", "Iyer", "Nair", "Reddy", "Patel", "Khan", "Singh",
    "Deshmukh", "Choudhury", "Bose", "Joshi", "Kulkarni", "Mehta", "Aggarwal", "Pandey", "Rao", "Das"
];

async function seedAuth() {
    console.log("Starting Final Auth Seeding...");

    // 1. System Admin
    await createAuth("admin-01", "Vikram Malhotra", "+911111111111");

    // 2. 25 Unique Theatre Owners (5 Cities x 5 Theatres)
    const cities = ["Bengaluru", "Mumbai", "Delhi", "Chennai", "Hyderabad"];
    const chains = ["PVR", "INOX", "Cinepolis", "Miraj", "Carnival"];

    for (const city of cities) {
        for (let i = 0; i < 5; i++) {
            const uid = `owner-${city.toLowerCase()}-${i}`;
            const name = `${FIRST_NAMES[Math.floor(Math.random() * FIRST_NAMES.length)]} ${LAST_NAMES[i]}`;
            const phone = `+9122222${cities.indexOf(city)}${i.toString().padStart(2, '0')}`;
            await createAuth(uid, `${chains[i]} ${city} Manager (${name})`, phone);
        }
    }

    // 3. 9-Level Upline (Vertical Chain)
    // Manoj is the 10th user in this chain
    for (let i = 1; i <= 9; i++) {
        const name = `${FIRST_NAMES[i]} ${LAST_NAMES[i]}`;
        await createAuth(`upline-${i}`, name, `+9191111111${i.toString().padStart(2, '0')}`);
    }

    // 4. Main User (Manoj) - The 10th Level
    await createAuth("user-main", "Manoj Kumar", "+919876543210");

    // 5. 10-Level Binary Downline below Manoj
    // Level 1: 2, Level 2: 4, ..., Level 10: 1024
    let totalCreated = 0;
    for (let level = 1; level <= 10; level++) {
        const nodesInLevel = Math.pow(2, level);
        console.log("Seeding Level " + level + ": " + nodesInLevel + " users...");

        for (let i = 0; i < nodesInLevel; i++) {
            const uid = `downline-L${level}-N${i}`;
            const fname = FIRST_NAMES[Math.floor(Math.random() * FIRST_NAMES.length)];
            const lname = LAST_NAMES[Math.floor(Math.random() * LAST_NAMES.length)];
            const phone = `+91${level.toString().padStart(2, '0')}${i.toString().padStart(7, '0')}`;

            await createAuth(uid, fname + " " + lname, phone);
            totalCreated++;
        }
    }

    console.log("Success: Seeding Finished.");
    console.log("Total Users Created: " + (1 + 25 + 9 + 1 + totalCreated));
    process.exit(0);
}

async function createAuth(uid, name, phone) {
    try {
        await auth.deleteUser(uid).catch(() => {});
        await auth.createUser({ uid: uid, phoneNumber: phone, displayName: name });
    } catch (e) {
        if (e.code !== 'auth/invalid-phone-number') {
            console.error("Failed " + uid + ": " + e.message);
        }
    }
}

seedAuth();