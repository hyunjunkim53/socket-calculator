package socketprogramming;

import java.net.*;
import java.io.*;
import java.util.*; // ArrayList, Scanner, StringTokenizer
import java.util.concurrent.*; // ExecutorService, Executors

public class CalculatorServer {
	public static void main(String[] args) throws Exception {

		// 서버 포트 번호 설정
		int port = 1503;

		System.out.println("[Server] Starting... (port=" + port + ")");

		// 예외가 나도 ServerSocket을 자동으로 닫히게 하여 자원 누수 방지
		// 서버 소켓 생성 (클라이언트의 연결을 받을 준비)
		try (ServerSocket listener = new ServerSocket(port)) {
			// thread pool 생성 (연결될 때마다 새로운 스레드가 생겨서 여러 클라이언트와 동시에 통신 가능, 최대 20명 동시에 처리 가능)
			ExecutorService pool = Executors.newFixedThreadPool(20);
			System.out.println("[Server] Listening on " + port);

			try {
				while (true) {
					// 클라이언트 요청 대기 (클라이언트가 접속할 때까지 블록 상태)
					// 해당 포트 번호로 연결 요청이 오면 수락과 함께 새로운 소켓을 생성
					// 새 소켓으로 클라이언트와 통신
					Socket socket = listener.accept();
					System.out.println("[Server] Client connected: " + socket);
					// 연결이 수락되면 새로운 스레드에 전달
					pool.execute(new Calculator(socket));
				}
			} finally {
				// 서버가 종료 루트로 빠질 때 풀 정리
				pool.shutdown();
				System.out.println("[Server] Pool shutdown.");
			}

		} catch (BindException be) { // 해당 포트가 이미 다른 프로그램에 의해 사용중일 때, 포트 충돌 경고 안내
			System.err.println("[Server] Port " + port + " already in use.");
		} catch (IOException ioe) { // 네트워크 입출력, 소켓 등 예상치 못한 문제 발생시 네트워크 IO 오류를 잡아 원인 메세지 출력
			System.err.println("[Server] I/O error: " + ioe.getMessage());
		}

	}

	// Runnable을 구현한 내부 클래스
	// 각 클라이언트의 연결을 별도 스레드에서 처리
	private static class Calculator implements Runnable {
		private Socket socket; // 클라이언트와 연결된 소켓

		// 생성자: main에서 accept()한 소켓을 받아 저장
		Calculator(Socket socket) {
			this.socket = socket;
		}

		// run(): 이 스레드가 실제 클라이언트와 통신하는 곳
		@Override
		public void run() {
			System.out.println("Connected: " + socket);
			// Scanner/PrintWriter를 try-with-resources로 안전하게 관리
			// 서버 - 클라이언트 통신 입출구 역할 수행
			try (Scanner in = new Scanner(socket.getInputStream()); // 클라이언트가 보낸 데이터를 서버가 읽기 위해 사용
					// 서버가 결과를 클라이언트에게 보내기 위해 사용
					// PrintWriter를 통해 ASCII 기반으로 리턴 가능
					PrintWriter out = new PrintWriter(socket.getOutputStream(), true);) {
				// 한 클라이언트의 여러 요청을 처리하기 위해 while문 사용 (클라이언트가 bye 보낼때까지 반복)
				while (true) {
					// 입력 스트림에 더 이상 읽을 라인이 없으면 루프 종료 (클라이언트가 연결을 끊거나 EOF에 도달한 경우, 클라이언트가 비정상 종료하는 경우
					// 서버가 감지하기 위해 사용)
					if (!in.hasNextLine()) {
						break;
					}
					// 클라이언트가 보낸 한 줄을 문자열로 읽고 앞뒤 공백 제거
					String expression = in.nextLine().trim();
					// 클라이언트가 실수로 공백만 입력했을 때 아무 처리하지 않고 다음 루프 수행하기 위해 사용
					if (expression.isEmpty()) {
						continue;
					}

					// 종료 명령 처리
					if (expression.equalsIgnoreCase("bye")) {
						System.out.println("The client has closed the connection: " + socket);
						out.print(ok("BYE"));
						out.flush();
						break;
					}

					// 받은 메세지를 기록하기 위해 사용
					System.out.println("RECEIVE from " + socket + " : " + expression);

					// 연산 수행 후 프로토콜 형식의 결과 문자열 반환 (calc는 프로토콜에 맞는 응답 문자열을 반환해야 함)
					String result = calc(expression);
					out.print(result); // 서버가 클라이언트로 응답을 전송
					out.flush();
				}
			} catch (IOException ioe) { // 소켓 읽고 쓰기, 스트림 등에서 발생한 IO 예외 처리 위해 사용
				System.err.println("I/O error with client " + socket + " : " + ioe.getMessage());
			} catch (Exception e) { // calc() 내부 오류나 예기치 못한 런타임 에러를 잡기 위해 사용
				System.err.println("Error in client handler for " + socket + " : " + e.getMessage());
			} finally {
				try {
					socket.close(); // 스레드 종료 전 항상 소켓을 닫아 자원 해제 (OS 자원 누수 방지 위해 사용)
				} catch (IOException ignore) {
				}
				System.out.println("Connection closed: " + socket);
			}
		}

	}

	private static String calc(String exp) {
		// 토큰화: 공백 기준으로 분리 (연속 공백 허용)
		StringTokenizer st = new StringTokenizer(exp, " ");
		// 토큰이 3개가 아니면 경고 메세지를 줌
		if (st.countTokens() != 3) {
			return err(400, "Bad Request", "INVALID_ARGUMENT_COUNT", "format: OPERATION A B (e.g. ADD 10 20)"); // 입력 토큰이 3개가
																											// 아닌 경우
		}

		String operator = st.nextToken().toUpperCase(Locale.ROOT); // 첫번째 토큰을 가져와서 대문자로 변환 ex) ADD
		String num1 = st.nextToken(); // 두 번째 토큰을 가져옴 ex) 10
		String num2 = st.nextToken(); // 세 번째 토큰을 가져옴 ex) 20

		double a, b;
		try { // 문자열을 숫자로 변환 (계산을 위해서)
			a = Double.parseDouble(num1);
			b = Double.parseDouble(num2);
		} catch (NumberFormatException nfe) {
			return err(400, "Bad Request", "NUMBER_FORMAT", "A and B must be numbers"); // 숫자 3개 BUT 숫자 자리에 숫자가 아닌게 들어있는
																						// 경우
		}

		switch (operator) {
		case "ADD":
			return ok(a + b);
		case "SUB":
			return ok(a - b);
		case "MUL":
			return ok(a * b);
		case "DIV":
			if (b == 0.0)
				return err(422, "UNPROCESSABLE_ENTITY", "DIV_BY_ZERO", "divided by zero");
			return ok(a / b);
		default:
			return err(501, "NOT_IMPLEMENTED", "UNKNOWN_OPERATION", "supported ADD, SUB, MUL, DIV");
		}
	}

	// 성공 응답: MYP 프로토콜 기반 응답
	private static String ok(double value) {
		String result = (value == Math.rint(value)) ? String.valueOf((long) Math.rint(value)) : String.valueOf(value);

		return "MYP/1.0 200 OK\n" + "Result: " + result + "\n" + "\n";
	}

	// 문자열 응답용 (BYE도 통일하기 위해 추가)
	private static String ok(String value) {
		return "MYP/1.0 200 OK\n" + "Result: " + value + "\n\n";
	}

	// 에러 응답: MYP 프로토콜 기반 응답
	private static String err(int code, String status, String type, String detail) {
		return "MYP/1.0 " + code + " " + status + "\n" + "Error: " + type + "\n" + "Message: " + detail + "\n" + "\n";
	}

}
