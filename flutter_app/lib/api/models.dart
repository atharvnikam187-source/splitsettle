int _toInt(dynamic value) => (value as num).toInt();

class Member {
  final int id;
  final String name;

  const Member({required this.id, required this.name});

  factory Member.fromJson(Map<String, dynamic> json) =>
      Member(id: _toInt(json['id']), name: json['name'] as String);
}

class GroupSummary {
  final int id;
  final String name;
  final int memberCount;

  const GroupSummary({required this.id, required this.name, required this.memberCount});

  factory GroupSummary.fromJson(Map<String, dynamic> json) => GroupSummary(
        id: _toInt(json['id']),
        name: json['name'] as String,
        memberCount: _toInt(json['memberCount']),
      );
}

class GroupDetail {
  final int id;
  final String name;
  final List<Member> members;

  const GroupDetail({required this.id, required this.name, required this.members});

  factory GroupDetail.fromJson(Map<String, dynamic> json) => GroupDetail(
        id: _toInt(json['id']),
        name: json['name'] as String,
        members: (json['members'] as List)
            .map((m) => Member.fromJson(m as Map<String, dynamic>))
            .toList(),
      );
}

class Share {
  final Member member;
  final int sharePaise;

  const Share({required this.member, required this.sharePaise});

  factory Share.fromJson(Map<String, dynamic> json) => Share(
        member: Member.fromJson(json['member'] as Map<String, dynamic>),
        sharePaise: _toInt(json['sharePaise']),
      );
}

class Expense {
  final int id;
  final String kind;
  final String description;
  final int amountPaise;
  final Member paidBy;
  final List<Share> shares;
  final DateTime createdAt;

  const Expense({
    required this.id,
    required this.kind,
    required this.description,
    required this.amountPaise,
    required this.paidBy,
    required this.shares,
    required this.createdAt,
  });

  bool get isPayment => kind == 'PAYMENT';

  factory Expense.fromJson(Map<String, dynamic> json) => Expense(
        id: _toInt(json['id']),
        kind: json['kind'] as String,
        description: json['description'] as String,
        amountPaise: _toInt(json['amountPaise']),
        paidBy: Member.fromJson(json['paidBy'] as Map<String, dynamic>),
        shares: (json['shares'] as List)
            .map((s) => Share.fromJson(s as Map<String, dynamic>))
            .toList(),
        createdAt: DateTime.parse(json['createdAt'] as String).toLocal(),
      );
}

/// Positive [netPaise]: this member should get money back. Negative: this member owes.
class Balance {
  final Member member;
  final int netPaise;

  const Balance({required this.member, required this.netPaise});

  factory Balance.fromJson(Map<String, dynamic> json) => Balance(
        member: Member.fromJson(json['member'] as Map<String, dynamic>),
        netPaise: _toInt(json['netPaise']),
      );
}

class TransferItem {
  final Member from;
  final Member to;
  final int amountPaise;

  const TransferItem({required this.from, required this.to, required this.amountPaise});

  factory TransferItem.fromJson(Map<String, dynamic> json) => TransferItem(
        from: Member.fromJson(json['from'] as Map<String, dynamic>),
        to: Member.fromJson(json['to'] as Map<String, dynamic>),
        amountPaise: _toInt(json['amountPaise']),
      );
}

class SettlementPlan {
  final List<TransferItem> transfers;
  final int transferCount;
  final int unsimplifiedTransferCount;

  const SettlementPlan({
    required this.transfers,
    required this.transferCount,
    required this.unsimplifiedTransferCount,
  });

  factory SettlementPlan.fromJson(Map<String, dynamic> json) => SettlementPlan(
        transfers: (json['transfers'] as List)
            .map((t) => TransferItem.fromJson(t as Map<String, dynamic>))
            .toList(),
        transferCount: _toInt(json['transferCount']),
        unsimplifiedTransferCount: _toInt(json['unsimplifiedTransferCount']),
      );
}
