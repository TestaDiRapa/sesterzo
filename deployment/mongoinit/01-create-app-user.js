const user = process.env.MONGODB_APP_USR;
const pwd = process.env.MONGODB_APP_PWD;

if (!user || !pwd) {
	throw new Error("MONGODB_APP_USR and MONGODB_APP_PWD must be set");
}

db.getSiblingDB("sesterzo").createUser({
	user: user,
	pwd: pwd,
	roles: [{ role: "readWrite", db: "sesterzo" }],
});
