/**
 * 비밀번호 변경 스크립트
 *
 * 사용법: node update-password.js --email=이메일 --password=새비밀번호 [DB옵션들]
 *
 * 예시: node update-password.js --email=admin@solarmatch.co.kr --password=solarmatch12!
 *
 * DB옵션들:
 * --db-host=DB호스트
 * --db-port=DB포트
 * --db-name=DB스키마명
 * --db-user=DB사용자명
 * --db-password=DB비밀번호
 */
import inquirer from "inquirer";
import mysql from "mysql2/promise";
import bcrypt from "bcryptjs";

const parseArgs = (argv) => {
  const result = {};
  for (let i = 0; i < argv.length; i += 1) {
    const arg = argv[i];
    if (!arg.startsWith("--")) {
      continue;
    }
    const [rawKey, maybeValue] = arg.substring(2).split("=");
    let value = maybeValue;
    if (value === undefined) {
      const next = argv[i + 1];
      if (next && !next.startsWith("--")) {
        value = next;
        i += 1;
      } else {
        value = true;
      }
    }
    result[rawKey] = value;
  }
  return result;
};

const normalizeAnswer = (value) => {
  if (value === undefined || value === null) {
    return "";
  }
  return typeof value === "string" ? value : String(value);
};

const toCamelCaseEnv = (key) => key.replace(/-/g, "_").toUpperCase();
const toSystemProp = (key) => key.replace(/-/g, ".");

const resolveOption = async ({
  key,
  args,
  required = false,
  promptConfig,
  transform = (value) => value,
}) => {
  const argValue = args[key];
  if (argValue !== undefined && argValue !== true && argValue !== "") {
    return transform(String(argValue));
  }

  const envKey = toCamelCaseEnv(key);
  const envValue = process.env[envKey];
  if (envValue) {
    return transform(envValue.trim());
  }

  const systemPropKey = toSystemProp(key);
  const systemPropValue =
    process.env[`npm_config_${systemPropKey.replace(/\./g, "_")}`] ??
    process.env[systemPropKey] ??
    process.env[systemPropKey.toUpperCase()];
  if (systemPropValue) {
    return transform(systemPropValue.trim());
  }

  if (required) {
    const answers = await inquirer.prompt([{ ...promptConfig, name: "value" }]);
    const normalized = normalizeAnswer(answers.value);
    if (!normalized || normalized.trim() === "") {
      throw new Error(`'${key}' 값이 필요합니다.`);
    }
    return transform(normalized.trim());
  }

  if (promptConfig) {
    const answers = await inquirer.prompt([{ ...promptConfig, name: "value" }]);
    const normalized = normalizeAnswer(answers.value).trim();
    return normalized ? transform(normalized) : null;
  }

  return null;
};

const main = async () => {
  const args = parseArgs(process.argv.slice(2));

  const dbHost = await resolveOption({
    key: "db-host",
    args,
    promptConfig: {
      type: "input",
      message: "DB 호스트를 입력하세요",
      default: "localhost",
    },
    transform: (value) => value || "localhost",
  });

  const dbPort = await resolveOption({
    key: "db-port",
    args,
    promptConfig: {
      type: "number",
      message: "DB 포트를 입력하세요",
      default: 3306,
    },
    transform: (value) => Number(value) || 3306,
  });

  const dbName = await resolveOption({
    key: "db-name",
    args,
    promptConfig: {
      type: "input",
      message: "DB 스키마명을 입력하세요",
      default: "solarmatch",
    },
    transform: (value) => value || "solarmatch",
  });

  const dbUser = await resolveOption({
    key: "db-user",
    args,
    promptConfig: {
      type: "input",
      message: "DB 사용자명을 입력하세요",
      default: "solarmatch_user",
    },
    transform: (value) => value || "solarmatch_user",
  });

  const dbPassword = await resolveOption({
    key: "db-password",
    args,
    promptConfig: {
      type: "password",
      message: "DB 비밀번호를 입력하세요",
      mask: "*",
    },
    transform: (value) => value || "",
  });

  const email = await resolveOption({
    key: "email",
    args,
    required: true,
    promptConfig: {
      type: "input",
      message: "비밀번호를 변경할 이메일을 입력하세요",
      validate: (value) =>
        Boolean(value && value.includes("@")) || "유효한 이메일을 입력하세요.",
    },
  });

  const newPassword = await resolveOption({
    key: "password",
    args,
    required: true,
    promptConfig: {
      type: "password",
      message: "새 비밀번호를 입력하세요",
      mask: "*",
      validate: (value) =>
        (value && value.length >= 8) || "비밀번호는 8자 이상이어야 합니다.",
    },
  });

  const connection = await mysql.createConnection({
    host: dbHost,
    port: dbPort,
    user: dbUser,
    password: dbPassword,
    database: dbName,
  });

  try {
    // bcrypt 해시 생성
    const salt = await bcrypt.genSalt(10);
    const hashedPassword = await bcrypt.hash(newPassword, salt);

    // 사용자 존재 확인
    const [users] = await connection.execute(
      "SELECT id, email FROM users WHERE email = ? AND deleted_at IS NULL",
      [email]
    );

    if (users.length === 0) {
      console.error(
        `❌ 이메일 '${email}'에 해당하는 사용자를 찾을 수 없습니다.`
      );
      process.exit(1);
    }

    // 비밀번호 업데이트
    await connection.execute(
      "UPDATE users SET password = ?, updated_at = NOW() WHERE email = ? AND deleted_at IS NULL",
      [hashedPassword, email]
    );

    console.log("✅ 비밀번호가 성공적으로 변경되었습니다.");
    console.log(` - 이메일: ${email}`);
  } catch (error) {
    console.error("❌ 비밀번호 변경에 실패했습니다.");
    console.error(error.message);
    process.exitCode = 1;
  } finally {
    await connection.end();
  }
};

main().catch((error) => {
  console.error("❌ 예상치 못한 오류가 발생했습니다.");
  console.error(error);
  process.exit(1);
});
