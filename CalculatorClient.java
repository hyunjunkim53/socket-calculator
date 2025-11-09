package socketprogramming;

import java.net.*; // Socket, ConnectException
import java.io.*; // FileInputStream
import java.util.*; // Properties, Scanner, PrintWriter, NoSuchElementException

// 계산기 클라이언트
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
		// server_info.dat 파일을 읽기 모드로 연후, Properties 객체에 저장
		try (FileInputStream fis = new FileInputStream(configFile)) {
			props.load(fis);
			System.out.println("[Client] Loaded config from " + configFile);
		} catch (FileNotFoundException e) { // 파일이 없을 시 위에서 지정한 기본값(localhost, 1503) 사용
			System.out.println("[Client] " + configFile + " not found. Using default settings.");
		} catch (IOException e) { // 파일은 존재하지만 읽기 도중 에러 발생 시 기본값 사용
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

			System.out.println("[Client] Local Port: " + socket.getLocalPort());
			System.out.println("[Client] Connected. Enter command (e.g. ADD 10 20) or bye to exit.");
			// 사용자 입력을 반복적으로 받아 서버에 전달하고, 서버 응답을 읽어 출력
			while (true) {
				System.out.print(">>> ");
				String input = sc.nextLine().trim(); // 사용자 입력 한 줄 단위로 읽고, 앞뒤 공백 제거한 후 문자열 형태로 저장
				// 빈 입력 -> continue
				if (input.isEmpty()) {
					continue;
				}

				out.println(input); // 사용자가 입력한 명령을 \n을 붙여 서버로 전송 (ADD 10 20\n)

				readResponse(in); // 서버의 응답을 읽은 후 출력

				// 사용자가 종료 명령 bye를 치면 루프 탈출
				if (input.equalsIgnoreCase("bye"))
					break;
			}

		} catch (ConnectException e) { // 서버가 켜져 있지 않거나 포트가 맞지 않아 연결이 거부될 때 발생
			System.out.println("[Client] Server connection failed (connection refused).");
		} catch (IOException e) { // 소켓/스트림 관련 입출력 오류 발생 시 처리
			System.out.println("[Client] I/O error: " + e.getMessage());
		}

		System.out.println("[Client] Disconnected.");
	}

	// MYP 프로토콜 응답 출력
	// 서버 응답이 여러 줄 일수 있으므로 한 줄씩 읽고, 빈줄이 나오면 하나의 응답 메세지가 끝난 것으로 판단하여 읽기 종료
	private static void readResponse(Scanner in) {
		try {
			while (in.hasNextLine()) { // 입력 스트림에 읽을 줄이 있으면 반복 실행
				String line = in.nextLine(); // 서버가 보낸 응답 한 줄 읽기
				System.out.println(line); // 읽어온 줄을 콘솔에 출력
				// MYP 프로토콜 규칙: 응답 끝은 빈 줄로 구분하므로, 빈 줄이면 읽기 종료
				if (line.isEmpty())
					break;
			}
		} catch (NoSuchElementException e) { // 서버가 소켓을 닫아 더 이상 데이터를 읽을 수 없을 때 발생
			System.out.println("[Client] Connection lost.");
		}
	}
}
