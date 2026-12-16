# Red-Black Tree 심화

이 문서는 [Red-Black Tree 개념](Red-Black-Tree_개념.md)의 균형 규칙이 왜 높이를 제한하는지, 회전이 정렬 순서를 어떻게 보존하는지, AVL과 Java 구현에서 어떤 차이가 있는지를 다룬다.

## 검정 높이가 트리 높이를 제한하는 원리

`black height`는 노드에서 아래 NIL leaf까지 가는 경로에 포함된 black 노드 수다. Red-Black 규칙은 같은 출발점에서 leaf까지 가는 경로의 black height를 같게 만들고, red 노드의 연속을 금지한다.

- 한 경로에 black 노드가 `b`개 있으면, red 노드는 black 노드 사이에 최대 하나씩만 올 수 있다.
- 따라서 가장 긴 경로의 노드 수는 가장 짧은 경로의 약 두 배를 넘지 않는다.
- 높이 `h`인 트리의 black 높이는 최소 `h/2`다. black 높이가 `b`인 트리는 최소 `2^b - 1`개의 내부 노드를 가져야 한다.
- 이를 합치면 `h ≤ 2 log₂(n + 1)`이라는 상한을 얻는다. 그래서 탐색·삽입·삭제는 `O(log n)`으로 제한된다.

완벽하게 좌우가 같은 트리를 요구하지 않고도, 선형 체인으로 길어지는 상황을 막는 것이 핵심이다.

## 회전은 키 순서를 보존한다

왼쪽 회전에서 `x`의 오른쪽 자식 `y`가 위로 올라오고, `y`의 왼쪽 서브트리는 `x`의 오른쪽으로 이동한다. 회전 전후 중위 순회 순서는 `A, x, B, y, C`로 같다. 따라서 BST의 정렬 조건은 유지하면서 높이를 조정할 수 있다. 회전은 노드의 포인터 연결을 바꾸며, 키와 값은 그대로 둔다. 단계별 예시는 [회전과 재색칠 애니메이션](회전과-재색칠.svg)에서 볼 수 있다.

## OpenJDK `TreeMap.put` 삽입 코드

`put`은 먼저 `compareTo` 또는 `Comparator`로 내려갈 방향을 찾아 빈 자리에 새 노드를 연결한다. OpenJDK의 `addEntry` 핵심은 다음과 같다.

```java
Entry<K,V> e = new Entry<>(key, value, parent);
if (addToLeft) parent.left = e;
else parent.right = e;
fixAfterInsertion(e);
```

실제 소스의 다음 단계는 `fixAfterInsertion`이다. 새 노드를 red로 두고, 부모도 red여서 규칙을 어긴 동안 부모·삼촌·조부모의 색을 보고 복구한다. 메서드 끝에서는 루트를 black으로 고정한다.

```java
x.color = RED;
// 부모와 삼촌의 색에 따라 재색칠 또는 회전
root.color = BLACK;
```

삽입 복구의 핵심 분기는 두 가지다.

1. **삼촌이 red:** 부모와 삼촌을 black, 조부모를 red로 바꾸고 조부모 위치에서 위쪽 규칙을 다시 확인한다.
2. **삼촌이 black:** 꺾인 모양이면 먼저 부모를 기준으로 회전해 일직선으로 만든다. 이어 조부모를 기준으로 회전하고 부모·조부모 색을 바꾼다.

예를 들어 `10, 20, 30`을 순서대로 넣으면 30의 부모 20과 30이 모두 red가 된다. 삼촌은 없으므로 black으로 취급한다. 조부모 10을 왼쪽 회전하고 20을 black, 10을 red로 바꾸면 세 키의 순서는 그대로이고 높이는 줄어든다.

이 발췌는 전체 OpenJDK 메서드가 아니라 삽입 연결부다. 좌우 대칭 분기와 포인터 재연결은 [OpenJDK `TreeMap.java`](https://github.com/openjdk/jdk/blob/master/src/java.base/share/classes/java/util/TreeMap.java)에서 `addEntry`, `fixAfterInsertion`, `rotateLeft`, `rotateRight`를 따라가며 볼 수 있다. Java API는 TreeMap을 Red-Black Tree 기반으로 명시하고 주요 Map 연산의 `O(log n)`을 보장한다.

## AVL Tree와 균형 기준 비교

| 구분 | AVL Tree | Red-Black Tree |
|---|---|---|
| 균형 정보 | 각 노드의 balance factor, 즉 왼쪽·오른쪽 서브트리 높이 차 | 노드 색과 red-black 경로 규칙 |
| 균형 강도 | 보통 balance factor를 -1, 0, 1로 제한해 더 엄격함 | 덜 엄격하지만 높이 `O(log n)`을 보장 |
| 기대상 이점 | 트리가 더 낮아져 조회에 유리할 수 있음 | 갱신 때 균형 복구를 덜 수행할 수 있음 |
| 적합성을 가르는 요소 | 읽기와 조회 비중 | 조회와 삽입·삭제가 섞인 정도 |

이는 일반적인 트레이드오프이지 절대 규칙은 아니다. 실제 성능은 자료 분포, 읽기·쓰기 비율, 구현에 따라 달라진다. Java `TreeMap` API는 Red-Black Tree를 사용하고 주요 연산이 `O(log n)`이라고 명시하지만, AVL보다 빠른 이유 하나를 공식 선택 근거로 제시하지는 않는다.

`load factor`는 HashMap 테이블의 사용률을 가리키는 용어다. AVL에서 쓰는 용어는 `balance factor`이며, 노드의 **서브트리 높이 차**를 말한다. 노드의 depth 차가 아니다.

## TreeMap과 HashMap 트리 버킷

**TreeMap**은 전체 매핑을 하나의 정렬된 Red-Black Tree에 저장한다. 키의 자연 순서 또는 생성 시 지정한 `Comparator`로 배치하고, 순회와 범위 조회에도 이 정렬을 이용한다.

**HashMap**은 먼저 배열 버킷을 사용한다. 특정 버킷의 충돌이 많을 때 그 버킷만 TreeNode들로 바꿔 탐색을 완화한다. 트리 버킷은 주로 보정 해시 순서로 구성되며, 전체 Map을 키 순으로 정렬하지 않는다. HashMap의 순회 순서가 정렬된다는 보장도 없다.

## TreeMap의 비교자 주의점

TreeMap은 기본적으로 `Comparable.compareTo` 또는 설정한 `Comparator.compare` 결과로 키를 찾고 정렬한다. 비교 결과가 `0`이면 TreeMap은 그 키를 같은 정렬상 키로 취급한다. 이 비교 규칙이 `equals`와 일치하지 않으면 일반적인 `Map` 계약과 다른 결과가 생길 수 있다.

## 참고 자료

- [Java TreeMap API](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/TreeMap.html)
- [OpenJDK TreeMap 구현](https://github.com/openjdk/jdk/blob/master/src/java.base/share/classes/java/util/TreeMap.java)
- [Red-Black Tree 불변식과 높이 상한](https://www.cs.princeton.edu/~appel/papers/redblack.pdf)
- [BST 구현 성능 비교 연구](https://stanford.edu/~blp/papers/libavl.pdf)
