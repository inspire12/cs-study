# Red-Black Tree 개념

- 영역: 자료구조
- 기준 구현: Java `TreeMap` 및 OpenJDK `HashMap`의 트리 버킷
- 연결할 개념: 이진 탐색 트리, 트리 높이, 회전, AVL Tree, HashMap 충돌 처리

## 한 줄 정의

Red-Black Tree는 **이진 탐색 트리의 키 정렬 규칙에 색 규칙을 더해 높이를 제한하는 자기 균형 트리**다. 각 노드에는 red/black 색 정보가 있고, 삽입·삭제 뒤 색 변경과 회전으로 균형 규칙을 복구한다.

## 정렬과 색의 역할

- 키의 자연 순서 또는 `Comparator`가 노드의 왼쪽·오른쪽 위치를 정한다.
- red/black 색은 키 순서를 정하지 않는다. 트리의 높이를 제한하는 균형 정보다.
- 회전은 노드의 연결 관계를 바꾸지만 중위 순회의 키 순서는 보존한다.
- 균형 조정 자체는 저장된 키와 값의 내용을 바꾸지 않는다. `put`과 `remove`가 매핑을 바꾸는 동작은 별개다.

## 핵심 규칙

1. 각 노드는 red 또는 black이다.
2. 루트는 black이다.
3. 비어 있는 자식 위치(NIL leaf)는 black으로 취급한다.
4. red 노드의 자식은 모두 black이다. 따라서 red 노드가 연속될 수 없다.
5. 임의의 노드에서 그 아래 NIL leaf까지 가는 모든 경로는 같은 수의 black 노드를 가진다.

규칙 4는 한 경로에 red 노드가 연속으로 쌓이는 것을 막고, 규칙 5는 경로마다 black 수준을 같게 유지한다. 따라서 가장 긴 경로도 가장 짧은 경로의 대략 두 배를 넘지 않는다. 높이는 `O(log n)`으로 제한된다.

## 삽입과 삭제

키 비교로 이진 탐색 트리의 위치에 노드를 넣거나 제거하면 색 규칙이 깨질 수 있다. 구현은 주변 노드의 색을 보고 재색칠하거나 좌·우 회전을 적용해 규칙을 복구한다. 회전은 정렬 순서를 유지하면서 트리의 모양을 바꾸는 국소 구조 변경이다.

## 시각화: 삽입 과정

`10 → 20 → 30` 삽입에서 red-red 위반이 생기고, 좌회전과 색 변경으로 균형을 복구하는 흐름이다. 패널은 모두 정적인 단계 설명을 담고 있으며, 애니메이션은 현재 단계를 차례로 강조한다.

![10, 20, 30을 삽입하며 Red-Black Tree가 회전과 색 변경으로 균형을 맞추는 과정](회전과-재색칠.svg)

## 성능과 사용

- 탐색, 삽입, 삭제: `O(log n)` 최악 시간 복잡도.
- Java `TreeMap`: 전체 키를 정렬 상태로 유지하는 Red-Black Tree 기반 `NavigableMap`.
- Java `HashMap`: 기본 구조는 버킷 배열이다. 충돌이 많이 쌓인 버킷만 트리화할 수 있으며, 이 트리는 전체 Map의 키 순서를 제공하지 않는다.

## 더 깊게 보기

- [Red-Black Tree 심화](Red-Black-Tree_심화.md): 균형 규칙의 효과, 회전, AVL 비교, Java 구현
- [관련 질문과 답변 기록](Red-Black-Tree_질문.md)
- [TreeMap API](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/TreeMap.html)
- [OpenJDK TreeMap 소스](https://github.com/openjdk/jdk/blob/master/src/java.base/share/classes/java/util/TreeMap.java)
