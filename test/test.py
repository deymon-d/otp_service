import requests
import re
import os
from typing import Optional

BASE_URL = "http://localhost:8080/api"
TIMEOUT = 10

TEST_USERS = {
    "admin": {
        "username": "test_admin",
        "password": "AdminPass123!",
        "email": ,
        "phone": "+79991112233",
        "telegramChatId": 
    },
    "user": {
        "username": "test_user",
        "password": "UserPass123!",
        "email": ,
        "phone": "+79991112233",
        "telegramChatId": 
    },
    "user2": {
        "username": "test_user2",
        "password": "User2Pass123!",
        "email": ,
        "phone": "+79991112233",
        "telegramChatId": 
    }
}

class Colors:
    HEADER = '\033[95m'
    BLUE = '\033[94m'
    GREEN = '\033[92m'
    YELLOW = '\033[93m'
    RED = '\033[91m'
    END = '\033[0m'
    BOLD = '\033[1m'

def print_success(msg: str):
    print(f"{Colors.GREEN}✓ {msg}{Colors.END}")

def print_error(msg: str):
    print(f"{Colors.RED}✗ {msg}{Colors.END}")

def print_info(msg: str):
    print(f"{Colors.BLUE} {msg}{Colors.END}")

def print_warning(msg: str):
    print(f"{Colors.YELLOW} {msg}{Colors.END}")

def print_section(title: str):
    print(f"\n{Colors.BOLD}{Colors.HEADER}{'='*60}{Colors.END}")
    print(f"{Colors.BOLD}{Colors.HEADER}{title:^60}{Colors.END}")
    print(f"{Colors.BOLD}{Colors.HEADER}{'='*60}{Colors.END}\n")


class OTPTestClient:
    def __init__(self, base_url: str = BASE_URL):
        self.base_url = base_url
        self.tokens = {}
        self.users = {}
        self.results = {"passed": 0, "failed": 0, "total": 0}
    
    def log_request(self, method: str, url: str, status: int):
        status_color = Colors.GREEN if status < 400 else Colors.RED
        print(f"  {method} {url} {status_color}{status}{Colors.END}")
    
    def assert_status(self, response: requests.Response, expected_status: int, test_name: str) -> bool:
        if response.status_code == expected_status:
            print_success(f"{test_name} - статус {response.status_code}")
            self.results["passed"] += 1
            return True
        print_error(f"{test_name} - ожидался {expected_status}, получен {response.status_code}")
        print(f"    Ответ: {response.text[:200]}")
        self.results["failed"] += 1
        return False
    
    def assert_field_exists(self, data: dict, field: str, test_name: str) -> bool:
        if field in data:
            print_success(f"{test_name} - поле '{field}' присутствует")
            return True
        print_error(f"{test_name} - поле '{field}' отсутствует")
        return False
    
    def assert_field_value(self, data: dict, field: str, expected: any, test_name: str) -> bool:
        actual = data.get(field)
        if actual == expected:
            print_success(f"{test_name} - {field} = {expected}")
            return True
        print_error(f"{test_name} - ожидалось {expected}, получено {actual}")
        return False


def test_registration(client: OTPTestClient):
    print_section("1. ТЕСТЫ РЕГИСТРАЦИИ")
    print_info("Регистрация первого пользователя (должен стать ADMIN)")
    url = f"{client.base_url}/auth/register"
    payload = TEST_USERS["admin"].copy()
    
    response = requests.post(url, json=payload, timeout=TIMEOUT)
    
    client.log_request("POST", "/auth/register", response.status_code)
    
    if client.assert_status(response, 200, "Регистрация ADMIN"):
        data = response.json()
        if client.assert_field_exists(data, "token", "Токен в ответе"):
            client.tokens["admin"] = data["token"]
            client.users["admin"] = TEST_USERS["admin"].copy()
            print_info(f"  Токен получен: {client.tokens['admin'][:50]}...")
    
    print_info("\nРегистрация второго пользователя (должен стать USER)")
    payload = TEST_USERS["user"].copy()
    
    response = requests.post(url, json=payload, timeout=TIMEOUT)
    
    client.log_request("POST", "/auth/register", response.status_code)
    
    if client.assert_status(response, 200, "Регистрация USER"):
        data = response.json()
        if client.assert_field_exists(data, "token", "Токен в ответе"):
            client.tokens["user"] = data["token"]
            client.users["user"] = TEST_USERS["user"].copy()
    
    print_info("\nРегистрация третьего пользователя")
    payload = TEST_USERS["user2"].copy()
    
    response = requests.post(url, json=payload, timeout=TIMEOUT)
    if response.status_code == 200:
        client.tokens["user2"] = response.json()["token"]
        client.users["user2"] = TEST_USERS["user2"].copy()
        print_success("Регистрация USER2 успешна")
    
    print_info("\nРегистрация с существующим username")
    payload = TEST_USERS["admin"].copy()
    
    response = requests.post(url, json=payload, timeout=TIMEOUT)
    client.assert_status(response, 400, "Ошибка при дубликате username")
    if "error" in response.json():
        print_info(f"  Сообщение: {response.json()['error']}")
    
    print_info("\nРегистрация без username")
    payload = {"password": "test123", "email": "test@example.com"}
    response = requests.post(url, json=payload, timeout=TIMEOUT)
    client.assert_status(response, 400, "Ошибка при отсутствии username")
    
    print_info("Регистрация без password")
    payload = {"username": "testuser", "email": "test@example.com"}
    response = requests.post(url, json=payload, timeout=TIMEOUT)
    client.assert_status(response, 400, "Ошибка при отсутствии password")


def test_login(client: OTPTestClient):
    print_section("2. ТЕСТЫ ЛОГИНА")
    
    url = f"{client.base_url}/auth/login"
    
    print_info("Логин ADMIN пользователя")
    payload = {
        "username": TEST_USERS["admin"]["username"],
        "password": TEST_USERS["admin"]["password"]
    }
    
    response = requests.post(url, json=payload, timeout=TIMEOUT)
    
    client.log_request("POST", "/auth/login", response.status_code)
    
    if client.assert_status(response, 200, "Логин ADMIN"):
        data = response.json()
        if client.assert_field_exists(data, "token", "Токен в ответе"):
            client.tokens["admin"] = data["token"]
    
    print_info("\nЛогин USER пользователя")
    payload = {
        "username": TEST_USERS["user"]["username"],
        "password": TEST_USERS["user"]["password"]
    }
    
    response = requests.post(url, json=payload, timeout=TIMEOUT)
    client.assert_status(response, 200, "Логин USER")
    if response.status_code == 200:
        client.tokens["user"] = response.json()["token"]
    
    print_info("\nЛогин с неверным паролем")
    payload = {
        "username": TEST_USERS["admin"]["username"],
        "password": "wrong_password"
    }
    
    response = requests.post(url, json=payload, timeout=TIMEOUT)
    client.assert_status(response, 401, "Ошибка при неверном пароле")
    
    print_info("\nЛогин с несуществующим пользователем")
    payload = {
        "username": "nonexistent_user",
        "password": "somepass"
    }
    
    response = requests.post(url, json=payload, timeout=TIMEOUT)
    client.assert_status(response, 401, "Ошибка при несуществующем пользователе")


def test_generate_otp(client: OTPTestClient):
    print_section("3. ТЕСТЫ ГЕНЕРАЦИИ OTP")
    
    print_info("Генерация OTP через email (USER)")
    url = f"{client.base_url}/user/generate-otp?channel=email"
    headers = {"Authorization": f"Bearer {client.tokens['user']}"}
    
    response = requests.post(url, headers=headers, timeout=TIMEOUT)
    
    client.log_request("POST", "/user/generate-otp?channel=email", response.status_code)
    
    if client.assert_status(response, 200, "Генерация OTP (email)"):
        data = response.json()
        if client.assert_field_exists(data, "operationId", "operationId в ответе"):
            client.operation_id = data["operationId"]
            print_info(f"  operationId: {client.operation_id}")
    
    print_info("\nГенерация OTP через SMS")
    url = f"{client.base_url}/user/generate-otp?channel=sms"
    response = requests.post(url, headers=headers, timeout=TIMEOUT)
    client.assert_status(response, 200, "Генерация OTP (SMS)")
    
    print_info("\nГенерация OTP через Telegram")
    url = f"{client.base_url}/user/generate-otp?channel=telegram"
    response = requests.post(url, headers=headers, timeout=TIMEOUT)
    client.assert_status(response, 200, "Генерация OTP (Telegram)")

    print_info("\nГенерация OTP в файл")
    url = f"{client.base_url}/user/generate-otp?channel=file"
    response = requests.post(url, headers=headers, timeout=TIMEOUT)
    client.assert_status(response, 200, "Генерация OTP (file)")
    
    print_info("\nГенерация с неверным каналом")
    url = f"{client.base_url}/user/generate-otp?channel=invalid"
    response = requests.post(url, headers=headers, timeout=TIMEOUT)
    client.assert_status(response, 400, "Ошибка при неверном канале")
    
    print_info("\nГенерация без указания канала")
    url = f"{client.base_url}/user/generate-otp"
    response = requests.post(url, headers=headers, timeout=TIMEOUT)
    client.assert_status(response, 400, "Ошибка при отсутствии канала")
    
    print_info("\nГенерация без токена")
    url = f"{client.base_url}/user/generate-otp?channel=email"
    response = requests.post(url, timeout=TIMEOUT)
    client.assert_status(response, 401, "Ошибка при отсутствии токена")


def get_otp_from_file() -> Optional[str]:
    if not os.path.exists("otp_codes.log"):
        return None
    
    try:
        with open("otp_codes.log", "r") as f:
            content = f.read()
            matches = re.findall(r'OTP Code: (\d+)', content)
            if matches:
                return matches[-1]
    except Exception as e:
        print_warning(f"Не удалось прочитать файл otp_codes.log: {e}")
    
    return None

def test_validate_otp(client: OTPTestClient):
    print_section("4. ТЕСТЫ ВАЛИДАЦИИ OTP")
    
    print_info("Генерация OTP для последующей валидации")
    url = f"{client.base_url}/user/generate-otp?channel=file"
    headers = {"Authorization": f"Bearer {client.tokens['user']}"}
    
    response = requests.post(url, headers=headers, timeout=TIMEOUT)
    if response.status_code != 200:
        print_error("Не удалось сгенерировать OTP для теста валидации")
        return
    
    operation_id = response.json()["operationId"]
    print_info(f"  operationId: {operation_id}")
    
    otp_code = get_otp_from_file()
    if not otp_code:
        print_warning("Не удалось прочитать OTP код из файла, пропускаем тест валидации")
        return
    
    print_info(f"  OTP код из файла: {otp_code}")
    
    print_info("\nВалидация OTP с корректным кодом")
    url = f"{client.base_url}/user/validate-otp"
    payload = {
        "operationId": operation_id,
        "code": otp_code
    }
    
    response = requests.post(url, json=payload, headers=headers, timeout=TIMEOUT)
    
    client.log_request("POST", "/user/validate-otp", response.status_code)
    
    if response.status_code == 200:
        print_success("OTP валидирован успешно")
        if "message" in response.json():
            print_info(f"  Сообщение: {response.json()['message']}")
    else:
        print_error(f"Ошибка валидации: {response.text}")
    
    print_info("\nПовторная валидация того же кода (должна быть ошибка)")
    response = requests.post(url, json=payload, headers=headers, timeout=TIMEOUT)
    client.assert_status(response, 400, "Ошибка при повторной валидации")
    
    print_info("\nВалидация с неверным кодом")
    payload = {
        "operationId": operation_id,
        "code": "999999" if otp_code != "999999" else "000000"
    }
    response = requests.post(url, json=payload, headers=headers, timeout=TIMEOUT)
    client.assert_status(response, 400, "Ошибка при неверном коде")
    
    print_info("\nВалидация с несуществующим operationId")
    payload = {
        "operationId": "00000000-0000-0000-0000-000000000000",
        "code": "123456"
    }
    response = requests.post(url, json=payload, headers=headers, timeout=TIMEOUT)
    client.assert_status(response, 400, "Ошибка при несуществующем operationId")
    
    print_info("\nВалидация без operationId")
    payload = {"code": "123456"}
    response = requests.post(url, json=payload, headers=headers, timeout=TIMEOUT)
    client.assert_status(response, 400, "Ошибка при отсутствии operationId")
    
    print_info("Валидация без code")
    payload = {"operationId": operation_id}
    response = requests.post(url, json=payload, headers=headers, timeout=TIMEOUT)
    client.assert_status(response, 400, "Ошибка при отсутствии code")


def test_admin_operations(client: OTPTestClient):
    print_section("5. ТЕСТЫ АДМИНИСТРАТОРА")
    
    admin_headers = {"Authorization": f"Bearer {client.tokens['admin']}"}
    user_headers = {"Authorization": f"Bearer {client.tokens['user']}"}
    
    print_info("Обновление конфигурации OTP (админ)")
    url = f"{client.base_url}/admin/otp-config"
    payload = {
        "lifetimeSeconds": 300,
        "codeLength": 6
    }
    
    response = requests.put(url, json=payload, headers=admin_headers, timeout=TIMEOUT)
    
    client.log_request("PUT", "/admin/otp-config", response.status_code)
    
    if response.status_code == 200:
        print_success("Конфигурация OTP обновлена")
        if "message" in response.json():
            print_info(f"  Сообщение: {response.json()['message']}")
    
    print_info("\nОбновление с неверными значениями (слишком маленький lifetime)")
    payload = {"lifetimeSeconds": 30, "codeLength": 6}
    response = requests.put(url, json=payload, headers=admin_headers, timeout=TIMEOUT)
    client.assert_status(response, 400, "Ошибка при lifetime < 60")
    
    print_info("Обновление с неверными значениями (слишком маленькая длина кода)")
    payload = {"lifetimeSeconds": 300, "codeLength": 3}
    response = requests.put(url, json=payload, headers=admin_headers, timeout=TIMEOUT)
    client.assert_status(response, 400, "Ошибка при codeLength < 4")
    
    print_info("\nОбновление конфигурации пользователем (без прав)")
    payload = {"lifetimeSeconds": 300, "codeLength": 6}
    response = requests.put(url, json=payload, headers=user_headers, timeout=TIMEOUT)
    client.assert_status(response, 403, "Доступ запрещен для USER")
    
    print_info("\nПолучение списка пользователей (админ)")
    url = f"{client.base_url}/admin/users"
    
    response = requests.get(url, headers=admin_headers, timeout=TIMEOUT)
    
    client.log_request("GET", "/admin/users", response.status_code)
    
    if response.status_code == 200:
        users = response.json()
        print_success(f"Получен список из {len(users)} пользователей")
        for user in users:
            print(f"    - ID: {user.get('id')}, Username: {user.get('username')}, Role: {user.get('role')}")
        
        if users:
            client.user_to_delete = users[0].get("id")
    
    print_info("\nПолучение списка пользователей пользователем (без прав)")
    response = requests.get(url, headers=user_headers, timeout=TIMEOUT)
    client.assert_status(response, 403, "Доступ запрещен для USER")
    
    if hasattr(client, 'user_to_delete') and client.user_to_delete:
        print_info(f"\nУдаление пользователя с ID: {client.user_to_delete}")
        url = f"{client.base_url}/admin/users/{client.user_to_delete}"
        
        response = requests.delete(url, headers=admin_headers, timeout=TIMEOUT)
        client.assert_status(response, 200, f"Пользователь {client.user_to_delete} удален")
    
    print_info("\nУдаление несуществующего пользователя")
    url = f"{client.base_url}/admin/users/99999"
    response = requests.delete(url, headers=admin_headers, timeout=TIMEOUT)
    if response.status_code in [404]:
        print_success(f"Обработка удаления несуществующего пользователя: статус {response.status_code}")


def test_access_control(client: OTPTestClient):
    print_section("6. ТЕСТЫ РАЗГРАНИЧЕНИЯ ДОСТУПА")
    
    user_headers = {"Authorization": f"Bearer {client.tokens['user']}"}
    
    admin_endpoints = [
        ("GET", "/admin/users"),
        ("PUT", "/admin/otp-config")
    ]
    
    for method, endpoint in admin_endpoints:
        print_info(f"Попытка доступа USER к {endpoint}")
        url = f"{client.base_url}{endpoint}"
        
        if method == "GET":
            response = requests.get(url, headers=user_headers, timeout=TIMEOUT)
        else:
            response = requests.put(url, json={"lifetimeSeconds": 300}, headers=user_headers, timeout=TIMEOUT)
        
        client.assert_status(response, 403, f"Доступ к {endpoint} запрещен для USER")
    
    user_endpoints = [
        ("POST", "/user/generate-otp?channel=email"),
        ("POST", "/user/validate-otp")
    ]
    
    for method, endpoint in user_endpoints:
        print_info(f"Попытка доступа без токена к {endpoint}")
        url = f"{client.base_url}{endpoint}"
        
        if method == "POST":
            response = requests.post(url, timeout=TIMEOUT)
        else:
            response = requests.get(url, timeout=TIMEOUT)
        
        client.assert_status(response, 401, f"Доступ к {endpoint} без токена запрещен")


def run_all_tests():
    print_section("ЗАПУСК ТЕСТИРОВАНИЯ OTP СЕРВИСА")
    print_info(f"Base URL: {BASE_URL}")
    print_info(f"Timeout: {TIMEOUT} сек")
    
    try:
        response = requests.get(f"{BASE_URL}/auth/login", timeout=5)
        print_success("Сервер доступен")
    except requests.exceptions.ConnectionError:
        print_error("Сервер не доступен! Запустите сервер перед тестированием.")
        print_info("Запуск: ava -jar build/libs/otp_service-1.0.0.jar")
        return
    except Exception as e:
        print_error(f"Ошибка подключения: {e}")
        return
    
    client = OTPTestClient()
    
    test_registration(client)
    test_login(client)
    test_generate_otp(client)
    test_validate_otp(client)
    test_admin_operations(client)
    test_access_control(client)
    print_section("ИТОГОВЫЙ ОТЧЕТ")
    total = client.results["passed"] + client.results["failed"]
    print(f"Всего тестов: {total}")
    print(f"{Colors.GREEN}Пройдено: {client.results['passed']}{Colors.END}")
    print(f"{Colors.RED}Провалено: {client.results['failed']}{Colors.END}")
    
    if client.results["failed"] == 0:
        print(f"\n{Colors.GREEN}{Colors.BOLD}ВСЕ ТЕСТЫ ПРОЙДЕНЫ УСПЕШНО! {Colors.END}")
    else:
        print(f"\n{Colors.RED}{Colors.BOLD} ЕСТЬ ПРОВАЛЕННЫЕ ТЕСТЫ {Colors.END}")

if __name__ == "__main__":
    run_all_tests()
