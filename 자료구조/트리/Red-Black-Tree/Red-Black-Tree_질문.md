# Red-Black Tree 질문

학습 중 나온 질문을 기록한다. HashMap과 TreeMap 선택 흐름에서 나온 원문 질문은 [Map 선택 질문 목록](../../Map-선택/Map-선택_질문.md)에 있다.

## Q-001 · Red-Black Tree는 어떻게 균형을 유지할까?

- 상태: **답변함**
- 질문: 노드의 red/black 색 규칙이 높이를 어떻게 제한하며, 삽입 중 규칙이 깨지면 무엇을 조정할까?
- 답변 요약: 같은 경로의 black node 수와 red node 연속 금지 규칙이 높이를 제한한다. 삽입·삭제 후 재색칠과 좌·우 회전으로 복구한다.
- 추가 자료: [개념](Red-Black-Tree_개념.md), [심화](Red-Black-Tree_심화.md), [회전과 재색칠 SVG](회전과-재색칠.svg)

## 관련해서 나온 질문

- [TreeMap 내부 구현과 정렬](../../Map-선택/Map-선택_질문.md#q-002--treemap의-내부-트리는-어떤-구조일까)
- [노드 색과 키·값 변경 여부](../../Map-선택/Map-선택_질문.md#q-005--red-black-tree에서-색은-어떻게-정하고-데이터도-바뀔까)
- [AVL Tree와의 선택 기준](../../Map-선택/Map-선택_질문.md#q-004--avl-tree-대신-red-black-tree를-쓰는-이유는)
