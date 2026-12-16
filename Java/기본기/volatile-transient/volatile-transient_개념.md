# Java `volatile`, `synchronized`, `transient`

- 영역: Java
- 상태: 종료 플래그 확인 시점 이해, 증가 누락과 상호 배제 확인 완료
- 연결 주제: [HashMap의 동시성 안전성](../../../자료구조/HashMap/HashMap_개념.md#여러-스레드에서-사용할-때)

## `volatile`과 종료 플래그

**B가 종료를 요청하면 A는 언제 멈출까?** A가 다음에 `running`을 읽는 시점이 중요하다. 두 스레드는 같은 객체를 공유하고 B만 한 번 `false`를 쓴다고 가정한다.

### 1. 일반 필드라면 변경을 계속 놓칠 수 있다

```java
class Worker {
    private boolean running = true;

    void work() {                  // 스레드 A
        while (running) {
            // 다른 동기화가 없는 빈 루프
        }
    }

    void stop() {                  // 스레드 B
        running = false;
    }
}
```

소스 코드에는 반복할 때마다 조건을 확인한다고 쓰여 있다. 하지만 조건을 검사할 때마다 **공유 필드를 새로 읽는다**는 보장은 없다. B가 종료를 요청해도 A가 루프를 빠져나오지 못할 수 있다.

### 2. JIT가 반복 읽기를 생략하면 어떻게 될까?

위 `work()`에서 JIT가 필드 읽기를 반복문 밖으로 옮겼을 때의 동작을 Java로 표현하면 다음과 같다.

```java
// 최적화 전
while (running) {
}
```

```java
// 가능한 최적화 후의 동작을 나타낸 의사 코드
boolean snapshot = running;  // 처음 한 번만 공유 필드를 읽음
while (snapshot) {           // 이미 읽은 값을 재사용
}
```

A가 처음 읽은 값이 `true`라면 B가 `running`을 바꿔도 `snapshot`은 그대로다. CPU 캐시가 일관성을 유지해도 A가 공유 필드를 다시 읽지 않으면 변경을 알 수 없다.

이 코드는 [Java SE 21 언어 명세 17.3](https://docs.oracle.com/javase/specs/jls/se21/html/jls-17.html#jls-17.3)에서 허용하는 최적화의 예다. 실제 JIT가 생성한 기계어와 최적화 여부는 JVM과 루프 본문에 따라 달라진다. 본문에서 같은 필드를 변경하거나 동기화를 수행하면 이 변환을 그대로 적용할 수 없는 경우가 있다.

위 예시의 원본은 처음부터 일반 필드다. `volatile` 필드라면 [클래스 파일의 필드 정보](https://docs.oracle.com/javase/specs/jvms/se21/html/jvms-4.html#jvms-4.5)에 `ACC_VOLATILE` 표시가 남는다. JIT가 만든 기계어에는 자바 키워드가 직접 나타나지 않지만 이 공유 필드의 후속 읽기를 첫 값으로 대체할 수 없다.

### 3. volatile로 종료를 요청하면 언제 멈출까?

```java
private volatile boolean running = true;

void work() {                  // 스레드 A
    while (running) {
        doSomething();         // 한 번에 10초, 내부에서 running을 읽지 않음
    }
}

void stop() {                  // 스레드 B
    running = false;
}
```

| 시점 | A가 하는 일 | B가 하는 일 |
|---|---|---|
| 0초 | `true`를 읽고 작업 시작 | |
| 3초 | 진행 중인 작업을 계속 수행 | `running = false` 기록 |
| 약 10초 | 작업에서 돌아와 조건을 다시 읽고 `false`를 확인해 종료 | |

`volatile`을 붙이면 JIT는 위처럼 첫 값을 계속 재사용할 수 없다. **3초에 바뀌는 것은 종료 플래그다. A는 현재 작업을 마치고 다음 조건 검사에서 멈춘다.** 작업이 반환하지 않으면 다음 검사도 없다. 더 빠른 종료가 필요하면 작업 중간에도 종료 요청을 확인해야 한다.

### 4. 가시성과 happens-before

가시성은 한 스레드의 변경을 다른 스레드가 관찰할 수 있는 성질이다. 같은 volatile 필드에 대한 쓰기는 동기화 순서상 뒤따르는 읽기와 happens-before 관계를 만든다. JVM은 CPU 캐시를 사용하면서도 이 규칙을 지킬 수 있다.

이 관계는 종료 플래그 자체를 넘어 **신호를 쓰기 전에 준비한 데이터**에도 적용된다. 다음 예시에서는 A가 데이터를 준비하고 B가 읽는다.

### 신호를 보내는 순서가 결과를 바꾼다

두 스레드는 같은 객체를 공유한다. `data`의 초기값은 0이고 `ready`는 false다. A만 각 필드에 한 번씩 쓰고 다른 동기화는 없다. B는 `if (ready)`에서 true를 확인한 뒤 `data`를 읽는다. false라면 기다리지 않고 건너뛴다.

| A의 실행 순서 | ready 선언 | B가 true를 읽은 뒤 가능한 data |
|---|---|---|
| `data = 100; ready = true;` | volatile | 100만 가능 |
| `ready = true; data = 100;` | volatile | 0 또는 100 |
| `data = 100; ready = true;` | 일반 필드 | 0 또는 100 |

두 번째 경우에는 A가 신호를 보낸 직후 멈추면 B가 아직 초기값인 0을 읽는다. 세 번째 경우에는 A가 데이터를 먼저 썼어도 일반 필드의 쓰기와 읽기만으로 두 스레드 사이에 happens-before 관계가 생기지 않는다.

### 신호 앞뒤에 변수가 하나씩 있다면

```java
int a = 0, b = 0;
volatile boolean ready = false;

// Thread A
a = 10;
ready = true;
b = 20;

// Thread B
if (ready) {
    System.out.println(a);
    System.out.println(b);
}
```

B가 true를 읽었다면 출력은 **(10, 0) 또는 (10, 20)** 이다. [Java SE 21 언어 명세 17.4.4와 17.4.5](https://docs.oracle.com/javase/specs/jls/se21/html/jls-17.html#jls-17.4.4)에 따라 다음 순서로 판단한다.

1. A의 프로그램 순서상 `a = 10`은 `ready = true`보다 앞선다.
2. A의 volatile 쓰기는 동기화 순서상 뒤따르는 B의 같은 필드 읽기와 연결된다(synchronizes-with).
3. B는 신호를 읽은 뒤 a와 b를 읽는다. 추이성에 따라 A의 a 쓰기에서 B의 a 읽기까지 happens-before가 성립한다.

`b = 20`과 B의 b 읽기는 둘 다 신호 쓰기 뒤에 있다. **두 작업이 같은 작업 뒤에 온다는 사실만으로 둘 사이의 순서가 정해지지는 않는다.** 두 값을 모두 보장하려면 A에서 두 대입을 마친 뒤 마지막에 `ready = true`를 쓴다.

### 가시성과 원자성

두 스레드가 `volatile int count`의 초기값 0을 각각 읽은 뒤 둘 다 1을 쓰면 증가가 한 번 누락된다. 두 읽기 모두 그 시점의 최신 값을 읽었다. 증가 전체를 보호하려면 `AtomicInteger.incrementAndGet()`을 쓰거나 같은 락으로 읽기부터 쓰기까지 감싼다.

## `synchronized`: 상호 배제와 가시성

`synchronized`는 모니터 락을 이용해 임계 구역에 한 번에 한 스레드만 진입하게 한다. 같은 모니터를 사용하는 다른 `synchronized` 구역끼리는 한 스레드가 락을 놓을 때까지 진입할 수 없다. 또한 모니터 락을 놓는 동작은 이후 같은 모니터를 획득하는 동작보다 happens-before 관계상 앞선다. 따라서 임계 구역 보호와 메모리 가시성을 함께 제공한다.

```java
class Counter {
    private int count;

    synchronized void increment() {
        count++;
    }

    synchronized int get() {
        return count;
    }
}
```

인스턴스 `synchronized` 메서드는 해당 객체의 모니터를 사용한다. `static synchronized` 메서드는 해당 클래스의 `Class` 객체 모니터를 사용한다. 블록에 `synchronized (lock)`을 쓰면 지정한 `lock` 객체의 모니터를 사용한다. 상호 배제는 반드시 같은 락을 사용하는 코드 사이에서만 성립한다. 락을 사용하지 않는 다른 코드의 접근까지 자동으로 막지는 않는다.

## 두 기능 비교

| 구분 | `volatile` | `synchronized` |
|---|---|---|
| 보호 단위 | 하나의 필드에 대한 읽기·쓰기 | 같은 모니터로 보호하는 코드 구역 |
| 가시성·순서 | volatile 쓰기와 이후 같은 필드 읽기의 happens-before | 모니터 unlock과 이후 같은 모니터 lock의 happens-before |
| 상호 배제 | 제공하지 않음 | 제공함 |
| 여러 동작의 원자성 | `count++` 같은 복합 연산은 보장하지 않음 | 같은 락으로 전체 복합 연산을 감싸면 다른 같은 락 사용 스레드에 대해 보호 |
| 대표 용도 | 상태 플래그, 단일 값 공개 | 카운터 증가, 여러 필드의 불변식 유지, 복합 상태 변경 |

둘은 “가시성 대 원자성”처럼 완전히 분리된 선택지가 아니다. `synchronized`도 가시성 효과를 주고, `volatile`도 happens-before를 만들지만 상호 배제는 제공하지 않는다. 필요한 것이 한 필드의 최신 상태 관찰인지, 여러 동작을 하나의 임계 구역으로 보호하는 것인지에 따라 선택한다.

### `volatile Map`은 Map 연산을 보호하지 않는다

```java
private volatile Map<String, String> cache = new HashMap<>();
```

`volatile`은 `cache`라는 참조 필드에 적용된다. 예를 들어 다른 Map 객체로 참조를 바꾸는 동작의 가시성에는 영향을 주지만, `cache.put(...)`이 HashMap 내부 배열·노드·크기 값을 여러 단계로 변경하는 것을 원자적으로 만들지는 않는다. 참조를 volatile로 공개해도 공개 뒤의 HashMap 변경은 별도의 동기화가 필요하다.

## `transient`: 기본 직렬화에서 제외

`transient`는 Java 기본 직렬화에서 해당 인스턴스 필드를 저장 대상에서 제외한다. 직렬화하지 않는 객체나 일반적인 실행 중 접근의 가시성·동시성을 제어하지 않는다.

```java
private transient Map<String, String> cache;
```

객체를 역직렬화하면 생략된 필드는 기본값으로 복원된다. 여기서는 참조형 필드이므로 기본값은 `null`이다. 필요한 경우 `readObject` 같은 사용자 정의 역직렬화 로직에서 다시 초기화할 수 있다.

두 한정자는 함께 붙을 수도 있다.

```java
private transient volatile Map<String, String> cache;
```

이 경우 `transient`는 직렬화 포함 여부를, `volatile`은 참조 필드의 가시성·순서를 각각 다룬다. 어느 쪽도 HashMap 자체의 동시 변경을 안전하게 만들지 않는다.

## 여러 스레드에서 Map을 변경할 때

- 여러 스레드가 동시 접근하고 변경한다면 `ConcurrentHashMap`을 고려한다.
- `Collections.synchronizedMap(new HashMap<>())`은 동기화된 래퍼를 제공한다. 순회는 반환된 Map을 잠근 상태에서 해야 한다.
- 여러 단계로 이어지는 비즈니스 연산은 자료구조만 바꾸는 것으로 원자성이 생기지 않을 수 있다. 필요한 복합 연산에 `compute`, `putIfAbsent` 또는 외부 잠금 등 알맞은 원자성 경계를 둔다.

## 기억할 구분

| 한정자·구조 | 다루는 문제 | 보장하지 않는 것 |
|---|---|---|
| `volatile` | 단일 필드 읽기·쓰기의 가시성 및 순서 | 상호 배제, 여러 동작으로 된 연산의 원자성, HashMap 내부 연산의 동기화 |
| `synchronized` | 같은 모니터를 사용하는 코드의 상호 배제, unlock/lock 사이의 가시성 | 같은 락을 사용하지 않는 코드까지 보호하는 것 |
| `transient` | 기본 직렬화에서 필드 제외 | 가시성, 동기화, 원자성 |
| `ConcurrentHashMap` | Map의 동시 접근과 갱신 | 임의의 여러 Map 연산을 묶은 트랜잭션 원자성 |

## 면접 답변

volatile은 같은 필드의 쓰기와 후속 읽기를 연결해 가시성을 보장합니다. 하지만 두 스레드가 모두 0을 읽고 각각 1을 쓰면 한 번의 증가가 사라집니다. 모든 증가 연산을 같은 락으로 감싸면 읽기부터 쓰기까지 한 스레드씩 실행됩니다.

## 기술사 서술형 요약

공유 카운터의 갱신 손실은 읽기, 계산, 쓰기 사이에 다른 스레드가 개입할 때 발생한다. 동일 모니터의 상호 배제는 임계 구역의 중첩을 막고, 잠금 해제와 후속 획득의 happens-before 관계는 변경 결과의 가시성을 보장한다. 경합 시 대기 비용이 발생하므로 단순 상태 공개에는 volatile, 단일 카운터 증가에는 AtomicInteger, 복수 필드의 일관된 변경에는 공통 락을 고려한다.

## 참고 자료

- [Java Language Specification 17.4.5: Happens-before Order](https://docs.oracle.com/javase/specs/jls/se21/html/jls-17.html)
- [Java Language Specification 17.1: Synchronization](https://docs.oracle.com/javase/specs/jls/se21/html/jls-17.html#jls-17.1)
- [Java Language Specification 8.3.1.4: `volatile` Fields](https://docs.oracle.com/javase/specs/jls/se21/html/jls-8.html#jls-8.3.1.4)
- [The Java Tutorials: Intrinsic Locks and Synchronization](https://docs.oracle.com/javase/tutorial/essential/concurrency/locksync.html)
- [Java Object Serialization Specification: Default Serializable Fields](https://docs.oracle.com/en/java/javase/21/docs/specs/serialization/serial-arch.html)
- [Java SE 21 `ConcurrentHashMap`](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/ConcurrentHashMap.html)
- [Java SE 21 `Collections.synchronizedMap`](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/Collections.html#synchronizedMap(java.util.Map))
