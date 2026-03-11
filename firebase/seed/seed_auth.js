const { auth, MAIN_USER_UID } = require('./config');

const FIRST_NAMES = [
    "Aarav", "Vivaan", "Aditya", "Vihaan", "Arjun", "Sai", "Ishaan", "Ayaan", "Ananya", "Diya",
    "Saanvi", "Aditi", "Myra", "Anvi", "Prisha", "Riya", "Rahul", "Sneha", "Amit", "Priya"
];
const LAST_NAMES = [
    "Sharma", "Verma", "Gupta", "Malhotra", "Iyer", "Nair", "Reddy", "Patel", "Singh", "Deshmukh"
];

async function seedAuth() {
    console.log("Starting Authentication Seeding...");

    try {
        // 1. System Administrator
        await createAccount("admin-01", "Vikram Malhotra", "+911111111111");

        // 2. Theatre Owners (5 Cities x 5 Theatres = 25 Owners)
        const cities = ["Bengaluru", "Mumbai", "Delhi", "Chennai", "Hyderabad"];
        const chains = ["PVR", "INOX", "Cinepolis", "Miraj", "Carnival"];

        for (const city of cities) {
            for (let i = 0; i < 5; i++) {
                const uid = `owner-${city.toLowerCase()}-${i}`;
                const name = `${FIRST_NAMES[i]} ${LAST_NAMES[i]}`;
                const phone = `+9122222${cities.indexOf(city)}${i.toString().padStart(2, '0')}`;
                await createAccount(uid, `${chains[i]} ${city} Manager (${name})`, phone);
            }
        }

        // 3. Main User (Manoj Kumar)
        await createAccount(MAIN_USER_UID, "Manoj Kumar", "+919876543210");

        // 4. Upline Chain (9 users to simulate a mature network above you)
        for (let i = 1; i <= 9; i++) {
            const name = `${FIRST_NAMES[i % 20]} ${LAST_NAMES[i % 10]}`;
            await createAccount(`upline-${i}`, name, `+9191111111${i.toString().padStart(2, '0')}`);
        }

        console.log("Authentication seeding successfully completed.");
        process.exit(0);

    } catch (error) {
        console.error("Seeding failed:", error);
        process.exit(1);
    }
}

async function createAccount(uid, name, phone) {
    try {
        // We delete the user first to avoid "email/phone already exists" errors
        await auth.deleteUser(uid).catch(() => {});

        await auth.createUser({
            uid: uid,
            phoneNumber: phone,
            displayName: name
        });
        console.log(`Created Auth: ${name} (${uid})`);
    } catch (e) {
        console.error(`Failed to create ${uid}:`, e.message);
    }
}

seedAuth();