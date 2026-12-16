# Spring @Async에서 락이 걸리는 위치

- 기준은 Spring Framework 6.2.0과 OpenJDK 21 GA다. 특정 프로젝트의 실행기 설정은 가정하지 않는다.
- [뮤텍스와 세마포어](../../운영체제/뮤텍스와-세마포어/뮤텍스와-세마포어_개념.md)에서 배운 소유권과 허가 수를 실제 코드에 연결한다.

## 왜 배우는가

작업 큐가 안전해도 두 작업이 같은 재고를 동시에 차감할 수 있다. 락이 보호하는 대상과 락을 놓는 시점을 찾아보자.

## 먼저 설명해보기

워커 10개가 결제 요청을 전송한 뒤 응답을 기다리지 않고 복귀하면 아직 응답이 오지 않은 결제 요청은 몇 개까지 쌓일 수 있을까?

## 핵심 개념과 동작 순서

다른 빈에서 프록시를 통해 void 메서드를 호출한다. 실행기는 ThreadPoolTaskExecutor이고 큐 용량은 양수다.

| 순서 | 소스에서 볼 위치 | 실제 동작 |
|---|---|---|
| 1 | [AsyncAnnotationBeanPostProcessor](https://github.com/spring-projects/spring-framework/blob/v6.2.0/spring-context/src/main/java/org/springframework/scheduling/annotation/AsyncAnnotationBeanPostProcessor.java#L149) | 비동기 호출을 가로채는 어드바이저를 설정한다. |
| 2 | [AsyncExecutionInterceptor.invoke](https://github.com/spring-projects/spring-framework/blob/v6.2.0/spring-aop/src/main/java/org/springframework/aop/interceptor/AsyncExecutionInterceptor.java#L106) | 실행기를 고르고 실제 메서드 호출인 `invocation.proceed()`를 작업에 담는다. |
| 3 | [doSubmit](https://github.com/spring-projects/spring-framework/blob/v6.2.0/spring-aop/src/main/java/org/springframework/aop/interceptor/AsyncExecutionAspectSupport.java#L286) → [Spring submit](https://github.com/spring-projects/spring-framework/blob/v6.2.0/spring-context/src/main/java/org/springframework/scheduling/concurrent/ThreadPoolTaskExecutor.java#L407) → [JDK submit](https://github.com/openjdk/jdk21u/blob/jdk-21+35/src/java.base/share/classes/java/util/concurrent/AbstractExecutorService.java#L140) | Callable을 실행 가능한 작업으로 감싸 execute에 넘긴다. |
| 4 | [ThreadPoolExecutor.execute](https://github.com/openjdk/jdk21u/blob/jdk-21+35/src/java.base/share/classes/java/util/concurrent/ThreadPoolExecutor.java#L1361) | 코어 수 미만이면 새 워커에 바로 배정한다. 그 외에는 큐 삽입을 시도하고, 포화되면 최대 크기까지 증설을 시도한다. 실패 시 거부 정책을 적용한다. |
| 5 | [LinkedBlockingQueue.offer](https://github.com/openjdk/jdk21u/blob/jdk-21+35/src/java.base/share/classes/java/util/concurrent/LinkedBlockingQueue.java#L403)와 [take](https://github.com/openjdk/jdk21u/blob/jdk-21+35/src/java.base/share/classes/java/util/concurrent/LinkedBlockingQueue.java#L427) | 삽입과 인출에 각각 putLock과 takeLock을 쓴다. 빈 큐에서 take는 조건을 기다리며 락을 놓고, 깨어나면 다시 락을 얻어 조건을 확인한다. 시간 제한이 있는 워커는 poll을 쓸 수 있다. |
| 6 | [runWorker](https://github.com/openjdk/jdk21u/blob/jdk-21+35/src/java.base/share/classes/java/util/concurrent/ThreadPoolExecutor.java#L1131) | 큐의 락은 이미 풀렸다. 워커별 락을 잡고 task.run()을 실행한 뒤 finally에서 해제한다. |

### 같은 락을 공유하는 범위

- [mainLock](https://github.com/openjdk/jdk21u/blob/jdk-21+35/src/java.base/share/classes/java/util/concurrent/ThreadPoolExecutor.java#L469)은 워커 집합의 추가와 제거 등을 보호한다. 워커 수를 바꿀 때는 [CAS](https://github.com/openjdk/jdk21u/blob/jdk-21+35/src/java.base/share/classes/java/util/concurrent/ThreadPoolExecutor.java#L915)도 사용한다.
- [Worker](https://github.com/openjdk/jdk21u/blob/jdk-21+35/src/java.base/share/classes/java/util/concurrent/ThreadPoolExecutor.java#L597)는 AQS 기반의 재진입 불가 락이다. 풀에서 유휴 워커를 깨울 때 실행 중인 작업을 잘못 인터럽트하지 않도록 구분한다. 워커별 락이므로 서로 다른 두 워커는 같은 빈의 메서드를 동시에 실행할 수 있다.
- [큐 선택](https://github.com/spring-projects/spring-framework/blob/v6.2.0/spring-context/src/main/java/org/springframework/scheduling/concurrent/ThreadPoolTaskExecutor.java#L327)에서 용량이 0 이하이면 SynchronousQueue를 사용하므로 위의 두 큐 락 설명은 적용되지 않는다.

## 작업 큐가 워커 수를 결정하는 과정

풀을 실행 중이고 스레드 생성이 가능한 상황을 가정한다. JDK는 현재 워커 수가 corePoolSize보다 작으면 워커를 만든다. 그다음에는 시간을 지정하지 않은 `offer(task)`를 먼저 시도한다. 실패할 때만 maximumPoolSize까지 늘리는 경로로 들어간다. 추가 생성도 실패하면 거부 정책을 실행한다.

| Spring queueCapacity | 양수 | 0 이하 |
|---|---|---|
| 기본 구현 | LinkedBlockingQueue | SynchronousQueue |
| offer 성공 조건 | 큐에 빈자리가 있다 | 즉시 받아 줄 소비자가 있다 |
| 모든 워커가 바쁠 때 | 남은 용량만큼 작업을 쌓는다 | 추가 워커 생성 또는 거부로 이어진다 |
| 비용 | 대기 지연과 작업 객체의 메모리 점유 | 스레드 증가, 하위 시스템 부하와 거부 가능성 |

`put()`은 공간이나 상대방을 기다릴 수 있다. 실행기가 사용하는 `offer()`는 그 조건을 기다리지 않는다. SynchronousQueue의 용량 0은 대기 작업을 쌓지 않는다는 뜻이다. 작업을 받을 워커가 기다리고 있으면 바로 인계할 수 있다.

### 코어 2개, 최대 5개인 풀에 동시에 작업이 들어온다면

처음에 워커가 없고 제출이 끝날 때까지 모든 작업이 계속 실행된다고 가정한다.

| 용량 | 첫 두 건 | 이후 처리 | 첫 거부 정책 호출 |
|---|---|---|---|
| 3 | 워커 두 개 시작 | 3~5번은 대기, 6~8번은 추가 워커가 바로 실행 | 9번 |
| 0 | 워커 두 개 시작 | 3~5번은 추가 워커가 바로 실행 | 6번 |

6번이 3번보다 먼저 시작할 수 있다. FIFO는 큐에 들어간 작업의 인출 순서에만 적용된다.

### 최대 100개인데 워커 10개만 바쁜 장애

코어 10개, 최대 100개, 큐 용량 Integer.MAX_VALUE에서 작업 10,000건을 제출하고 아무것도 완료되지 않았다면 워커 10개가 실행하고 9,990건은 대기한다. 큐에 여유가 있어 증설 경로까지 가지 않는다. 이때 유입량이 처리량을 계속 넘으면 대기 시간이 늘고 큐가 참조하는 요청 데이터가 힙에 남는다.

1. 활성 워커, 큐 길이, 제출부터 실행까지의 대기 시간, 처리 시간, 거부 건수를 함께 본다.
2. DB 커넥션과 외부 서비스의 허용 동시성을 보고 워커 상한을 정한다. 처리량이 초당 200건이고 대기 예산이 0.5초라면 대기 100건이 초기 추정치다. 처리 시간 편차가 크면 지연 상한은 보장되지 않는다.
3. 유한 큐와 거부 정책을 정한다. CallerRunsPolicy는 제출 스레드를 점유하므로 HTTP 요청 스레드나 이벤트 루프가 호출하는 경우 지연 전파를 고려한다.

[Spring 큐 생성](https://github.com/spring-projects/spring-framework/blob/v6.2.0/spring-context/src/main/java/org/springframework/scheduling/concurrent/ThreadPoolTaskExecutor.java#L327) / [JDK 실행 순서](https://github.com/openjdk/jdk21u/blob/jdk-21+35/src/java.base/share/classes/java/util/concurrent/ThreadPoolExecutor.java#L1361) / [SynchronousQueue 계약](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/SynchronousQueue.html)

## 비용과 트레이드오프

[SimpleAsyncTaskExecutor](https://github.com/spring-projects/spring-framework/blob/v6.2.0/spring-core/src/main/java/org/springframework/core/task/SimpleAsyncTaskExecutor.java#L270)에 양수 동시 실행 제한을 설정하면 [beforeAccess](https://github.com/spring-projects/spring-framework/blob/v6.2.0/spring-core/src/main/java/org/springframework/util/ConcurrencyThrottleSupport.java#L118)에서 실행 수를 검사한다. 한도에 도달한 호출자는 조건을 기다린다. 작업 종료 시 [afterAccess](https://github.com/spring-projects/spring-framework/blob/v6.2.0/spring-core/src/main/java/org/springframework/util/ConcurrencyThrottleSupport.java#L153)에서 카운트를 줄이고 대기자에게 신호를 보낸다. 두 스레드가 각각 짧게 같은 락을 얻었다가 직접 해제한다. 락 소유권을 넘기지 않는다.

실제 [Semaphore.acquire](https://github.com/openjdk/jdk21u/blob/jdk-21+35/src/java.base/share/classes/java/util/concurrent/Semaphore.java#L318)와 [release](https://github.com/openjdk/jdk21u/blob/jdk-21+35/src/java.base/share/classes/java/util/concurrent/Semaphore.java#L432)는 AQS 공유 모드를 사용한다. [허가 수 갱신](https://github.com/openjdk/jdk21u/blob/jdk-21+35/src/java.base/share/classes/java/util/concurrent/Semaphore.java#L182)에는 CAS를 쓴다. 위 두 실행기가 공통으로 이 클래스를 호출하는 것은 아니다.

## 내 말로 다시 설명하기

워커 10개가 비동기 요청을 전송하고 바로 복귀하면 이전 응답이 오기 전에 다음 10개를 전송할 수 있다. 진행 중인 호출을 10건으로 제한하려면 모든 요청이 공유하는 허가를 전송 전에 얻고 실제 종료 시 정확히 한 번 반환한다. 전송 자체가 실패해 콜백이 실행되지 않는 경로도 처리한다.

## 면접 답변

@Async는 실행기에 작업을 위임합니다. 풀과 큐의 락은 실행기 내부 자료구조를 보호합니다. 애플리케이션의 공유 재고에는 별도 동기화가 필요합니다.

## 기술사형 서술

실행기에서 상호 배제는 공유 자료구조의 무결성을, 조건 대기는 작업 도착이나 가용 용량에 따른 실행 조절을 담당한다. 외부 자원의 보호 범위는 요청의 실제 생명주기에 맞춰 설계한다.

## 복습

실행기 종류, 큐 용량, 작업 반환 시점이 바뀔 때 보호 범위를 다시 설명한다.
