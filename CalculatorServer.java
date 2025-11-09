package socketprogramming;

import java.net.*;
import java.io.*;
import java.util.*; // ArrayList, Scanner, StringTokenizer
import java.util.concurrent.*; // ExecutorService, Executors

// 계산기 서버
public class CalculatorServer {
	public static void main(String[] args) throws Exception {

		// 서버 포트 번호 설정 (1000번 이상 권장)
		int port = 1503;

		System.out.println("[Server] Starting... (port=" + port + ")");

		// 예외 발생 시 ServerSocket을 자동으로 닫히게 하여 자원 누수 방지
		// 서버 소켓 생성 (클라이언트의 연결을 받을 준비)
		try (ServerSocket listener = new ServerSocket(port)) {
			// thread pool 생성 (여러 스레드를 관리/재사용할 수 있게 하며, 최대 20개의 클라이언트 요청 동시 처리 가능)
			ExecutorService pool = Executors.newFixedThreadPool(20);
			System.out.println("[Server] Listening on " + port);

			try {
				while (true) {
					// 클라이언트 요청 대기 (클라이언트가 접속할 때까지 블록 상태)
					// 해당 포트 번호로 연결 요청이 오면 수락과 함께 새로운 소켓을 생성
					// 새로 생성한 소켓을 통해 클라이언트와 통신
					Socket socket = listener.accept();
					System.out.println("[Server] Client connected: " + socket);
					// 연결된 클라이언트 작업을 스레드 풀에 전달하여 병렬 처리
					pool.execute(new Calculator(socket));
				}
			} finally {
				// 서버가 종료 루트로 빠질 때 풀 정리
				pool.shutdown();
				System.out.println("[Server] Pool shutdown.");
			}

		} catch (BindException be) { // 해당 포트를 다른 프로그램/프로세스에서 쓰고 있을 때 발생
			System.err.println("[Server] Port " + port + " already in use.");
		} catch (IOException ioe) { // 네트워크나 스트림(데이터 송수신) 과정에서 오류가 났을 때 발생
			System.err.println("[Server] I/O error: " + ioe.getMessage());
		}

	}

	// Runnable을 구현한 내부 클래스 (멀티스레드 환경에서 독립 실행을 위해 설계)
	// 각 클라이언트의 요청을 별도 스레드에서 처리
	private static class Calculator implements Runnable {
		private Socket socket; // 해당 클라이언트와 1:1로 연결된 소켓

		// 생성자: accept()로 생성된 클라이언트 전용 소켓을 전달받아 저장
		Calculator(Socket socket) {
			this.socket = socket;
		}

		// run(): 스레드 풀에서 선택된 스레드가 실행하는 메서드로, 클라이언트 요청을 직접 처리하는 부분
		@Override
		public void run() {
			System.out.println("Connected: " + socket);
			// try-with-resources: 실행 종료 시 스트림과 소켓을 자동으로 close() 하여 자원 누수를 방지
			// 입력 스트림(in): 클라이언트가 보낸 요청을 한 줄씩 읽기 위해 사용
			// 출력 스트림(out): 서버의 응답을 클라이언트에게 텍스트(ASCII)로 전송하기 위해 사용
			try (Scanner in = new Scanner(socket.getInputStream());
					PrintWriter out = new PrintWriter(socket.getOutputStream(), true);) {
				// 하나의 클라이언트가 여러 요청을 보낼 수 있으므로, 연결이 종료될 때까지 반복 처리하기 위해 while문 사용
				while (true) {
					// 클라이언트가 연결을 종료했거나 입력 스트림이 닫힌 경우 반복 종료
					if (!in.hasNextLine()) {
						break;
					}
					// 클라이언트가 보낸 한 줄을 문자열로 읽고 앞뒤 공백 제거
					String expression = in.nextLine().trim();
					// 클라이언트가 실수로 공백만 입력했을 때 아무 처리하지 않고 다음 루프 수행하기 위해 사용
					if (expression.isEmpty()) {
						continue;
					}

					// bye(BYE) 수신 시 정상 종료 응답을 보내고 반복 종료
					if (expression.equalsIgnoreCase("bye")) {
						System.out.println("The client has closed the connection: " + socket);
						out.print(ok("BYE"));
						out.flush();
						break;
					}

					// 클라이언트에게 받은 요청을 로그로 남김 (디버깅/정상 작동 확인용)
					System.out.println("RECEIVE from " + socket + " : " + expression);

					// 연산 수행 후 프로토콜 형식의 결과 문자열 반환
					String result = calc(expression);
					out.print(result); // 계산 결과를 서버가 클라이언트에게 전송
					out.flush(); // 버퍼에 저장된 응답을 즉시 클라이언트로 전송
				}
			} catch (IOException ioe) { // 클라이언트와 통신(읽기/쓰기) 중 오류 발생
				System.err.println("I/O error with client " + socket + " : " + ioe.getMessage());
			} catch (Exception e) { // 계산 오류 또는 예상하지 못한 예외 발생
				System.err.println("Error in client handler for " + socket + " : " + e.getMessage());
			} finally {
				try {
					socket.close(); // 통신 종료 후 소켓 자원 해제
				} catch (IOException ignore) { // 소켓 닫는 과정에서 발생하는 IOException 예외를 무시 (이미 종료 단계이므로)
				}
				System.out.println("Connection closed: " + socket);
			}
		}

	}

	private static String calc(String exp) {
		// 입력된 문자열을 공백 기준(요청 프로토콜 설계에 의해)으로 분리하기 위해 StringTokenizer 사용
		// 연속 공백 허용
		StringTokenizer st = new StringTokenizer(exp, " ");
		// 토큰이 3개가 아니면 요청 프로토콜에 위반되므로 경고 400 에러 메세지 응답
		if (st.countTokens() != 3) {
			return err(400, "Bad Request", "INVALID_ARGUMENT_COUNT", "format: OPERATION A B (e.g. ADD 10 20)"); // 입력
																												// 토큰이
																												// 3개가
			// 아닌 경우
		}

		String operator = st.nextToken().toUpperCase(Locale.ROOT); // 첫번째 토큰 = 연산 명령 (대소문자 모두 허용) ex) ADD
		String num1 = st.nextToken(); // 두 번째 토큰 = 피연산자 (숫자) ex) 10
		String num2 = st.nextToken(); // 세 번째 토큰 = 피연산자 (숫자) ex) 20

		double a, b;
		try { // 계산을 위해 문자열을 double로 변환
			a = Double.parseDouble(num1);
			b = Double.parseDouble(num2);
		} catch (NumberFormatException nfe) { // 숫자 자리에 숫자가 아닌 값이 오면 400 에러 메세지 응답
			return err(400, "Bad Request", "NUMBER_FORMAT", "A and B must be numbers");
		}

		// operator 값에 따라 계산 수행
		switch (operator) {
		case "ADD":
			return ok(a + b);
		case "SUB":
			return ok(a - b);
		case "MUL":
			return ok(a * b);
		case "DIV":
			if (b == 0.0) // 0으로 나누는 경우 422 에러 메세지 응답
				return err(422, "UNPROCESSABLE_ENTITY", "DIV_BY_ZERO", "divided by zero");
			return ok(a / b);
		default: // 지원하지 않는 연산 요청 시 501 에러 메세지 응답
			return err(501, "NOT_IMPLEMENTED", "UNKNOWN_OPERATION", "supported ADD, SUB, MUL, DIV");
		}
	}

	// 정상 처리된 경우 MYP 프로토콜 기반 성공 응답 생성
	private static String ok(double value) {
		String result = (value == Math.rint(value)) ? String.valueOf((long) Math.rint(value)) : String.valueOf(value);

		return "MYP/1.0 200 OK\n" + "Result: " + result + "\n" + "\n";
	}

	// 문자열 응답용 (BYE도 통일하기 위해 추가)
	private static String ok(String value) {
		return "MYP/1.0 200 OK\n" + "Result: " + value + "\n\n";
	}

	// 오류 응답 생성 (모든 에러 케이스를 통일된 프로토콜 형태로 반환)
	private static String err(int code, String status, String type, String detail) {
		return "MYP/1.0 " + code + " " + status + "\n" + "Error: " + type + "\n" + "Message: " + detail + "\n" + "\n";
	}

}
