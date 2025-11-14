import bcrypt from "bcryptjs";

const password = process.argv[2];

if (!password) {
  console.error("사용법: node generate-hash.js <비밀번호>");
  process.exit(1);
}

(async () => {
  const salt = await bcrypt.genSalt(10);
  const hashedPassword = await bcrypt.hash(password, salt);
  console.log(hashedPassword);
})();
