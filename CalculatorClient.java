package socketprogramming;

import java.net.*; // Socket, ConnectException
import java.io.*; // FileInputStream
import java.util.*; // Properties, Scanner, PrintWriter, NoSuchElementException

public class CalculatorClient {
	public static void main(String[] args) {

		// Properties 클래스: 외부 설정 파일에서 서버 접속 정보를 읽어오기 위해 사용
		Properties props = new Properties();

		// 설정 파일이 없거나 문제가 있을 시 해당 기본 값을 사용
		props.setProperty("host", "localhost");
		props.setProperty("port", "1503");

		// 읽어올 설정 파일 이름
		String configFile = "server_info.dat";

		// 설정 파일 읽기 (파일이 없을 시 기본값 사용)
		// server_info.dat 파일을 읽기 모드로 연후, Properties 객체에 로드(저장)
		try (FileInputStream fis = new FileInputStream(configFile)) {
			props.load(fis);
			System.out.println("[Client] Loaded config from " + configFile);
		} catch (FileNotFoundException e) { // 파일이 없을 시 기본값 사용
			System.out.println("[Client] " + configFile + " not found. Using default settings.");
		} catch (IOException e) { // 읽기 도중 에러 발생 시 기본값 사용
			System.out.println("[Client] Config read error. Using default settings.");
		}

		// 설정 파일에서 host, port (string으로) 값 꺼내기
		String host = props.getProperty("host");
		int port = Integer.parseInt(props.getProperty("port"));

		System.out.println("[Client] Connecting to " + host + ":" + port);

		// 서버 연결 및 통신 시작
		try (Socket socket = new Socket(host, port); // 서버에 실제로 TCP 연결 요청을 보낼 소켓 생성
				Scanner in = new Scanner(socket.getInputStream()); // 서버로부터 메서지를 읽을 입력 통로 생성
				PrintWriter out = new PrintWriter(socket.getOutputStream(), true); // 서버로 메세지를 보낼 출력 통로 생성
				Scanner sc = new Scanner(System.in)) { // 사용자의 키보드 입력을 읽기 위한 객체 생성

			System.out.println("[Client] Connected. Enter command (e.g. ADD 10 20) or bye to exit.");

			// 사용자 입력을 반복적으로 받은 후 서버에 전달하고 응답 받기
			while (true) {
				System.out.print(">>> ");
				String input = sc.nextLine().trim(); // 사용자 입력 한 줄을 읽고 앞뒤 공백 제거
				// 빈 입력 -> continue
				if (input.isEmpty()) {
					continue;
				}

				out.println(input); // 사용자가 입력한 명령을 서버로 전송

				readResponse(in); // 서버의 응답을 읽은 후 출력

				// 사용자가 bye를 치면 입력 받기 종료
				if (input.equalsIgnoreCase("bye"))
					break;
			}

		} catch (ConnectException e) { // 서버가 꺼져 있거나 포트가 틀린 경우 예외 처리
			System.out.println("[Client] Server connection failed (connection refused).");
		} catch (IOException e) { // 통신 중 문제가 생겼을 때를 위한 예외 처리
			System.out.println("[Client] I/O error: " + e.getMessage());
		}

		System.out.println("[Client] Disconnected.");
	}

	// MYP 프로토콜 응답 출력 (빈 줄까지 읽어서 한 응답으로 처리)
	// 서버 응답을 읽고 출력하는 역할을 수행
	private static void readResponse(Scanner in) {
		try {
			while (in.hasNextLine()) { // 서버가 보낸 응답을 한 줄 씩 읽음 (읽을 수 있는 다음 줄이 있는 경우: true)
				String line = in.nextLine();
				System.out.println(line);
				// 빈 줄이 나오면 하나의 응답 메시지가 끝났다고 판단하고 종료
				if (line.isEmpty())
					break; 
			}
		} catch (NoSuchElementException e) {
			System.out.println("[Client] Connection lost.");
		}
	}
}
