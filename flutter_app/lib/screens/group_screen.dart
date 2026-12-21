import 'package:flutter/material.dart';
import 'package:intl/intl.dart';

import '../api/api_client.dart';
import '../api/models.dart';
import '../money.dart';
import '../widgets/message_view.dart';
import 'add_expense_screen.dart';

/// One group: its expenses, each member's balance, and the simplified settle-up plan.
class GroupScreen extends StatefulWidget {
  const GroupScreen({super.key, required this.api, required this.groupId, required this.groupName});

  final ApiClient api;
  final int groupId;
  final String groupName;

  @override
  State<GroupScreen> createState() => _GroupScreenState();
}

class _GroupScreenState extends State<GroupScreen> {
  GroupDetail? _group;
  List<Expense> _expenses = const [];
  List<Balance> _balances = const [];
  SettlementPlan? _plan;
  Object? _error;
  bool _loading = true;

  @override
  void initState() {
    super.initState();
    _load();
  }

  /// Loads everything in parallel so the three tabs always agree with each other.
  Future<void> _load() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final id = widget.groupId;
      final results = await Future.wait<Object>([
        widget.api.getGroup(id),
        widget.api.listExpenses(id),
        widget.api.balances(id),
        widget.api.settlementPlan(id),
      ]);
      if (!mounted) return;
      setState(() {
        _group = results[0] as GroupDetail;
        _expenses = results[1] as List<Expense>;
        _balances = results[2] as List<Balance>;
        _plan = results[3] as SettlementPlan;
        _loading = false;
      });
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _error = e;
        _loading = false;
      });
    }
  }

  Future<void> _addExpense() async {
    final group = _group;
    if (group == null) return;
    final added = await Navigator.of(context).push<bool>(MaterialPageRoute(
      builder: (_) => AddExpenseScreen(api: widget.api, group: group),
    ));
    if (added == true) _load();
  }

  Future<void> _deleteExpense(Expense expense) async {
    final ok = await _confirm(
      title: 'Delete "${expense.description}"?',
      message: 'Balances and the settle-up plan will be recalculated.',
      action: 'Delete',
    );
    if (!ok) return;
    try {
      await widget.api.deleteExpense(widget.groupId, expense.id);
      _load();
    } catch (e) {
      if (mounted) showError(context, e);
    }
  }

  Future<void> _markPaid(TransferItem t) async {
    final ok = await _confirm(
      title: 'Mark as paid?',
      message: '${t.from.name} paid ${t.to.name} ${formatPaise(t.amountPaise)}.',
      action: 'Mark paid',
    );
    if (!ok) return;
    try {
      await widget.api.recordPayment(
        groupId: widget.groupId,
        from: t.from.id,
        to: t.to.id,
        amount: paiseToAmountText(t.amountPaise),
      );
      _load();
    } catch (e) {
      if (mounted) showError(context, e);
    }
  }

  Future<bool> _confirm({required String title, required String message, required String action}) async {
    final result = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: Text(title),
        content: Text(message),
        actions: [
          TextButton(onPressed: () => Navigator.of(context).pop(false), child: const Text('Cancel')),
          FilledButton(onPressed: () => Navigator.of(context).pop(true), child: Text(action)),
        ],
      ),
    );
    return result ?? false;
  }

  @override
  Widget build(BuildContext context) {
    return DefaultTabController(
      length: 3,
      child: Scaffold(
        appBar: AppBar(
          title: Text(_group?.name ?? widget.groupName),
          actions: [
            IconButton(onPressed: _loading ? null : _load, icon: const Icon(Icons.refresh), tooltip: 'Refresh'),
          ],
          bottom: const TabBar(tabs: [
            Tab(text: 'Expenses'),
            Tab(text: 'Balances'),
            Tab(text: 'Settle up'),
          ]),
        ),
        floatingActionButton: _group == null
            ? null
            : FloatingActionButton.extended(
                onPressed: _addExpense,
                icon: const Icon(Icons.add),
                label: const Text('Add expense'),
              ),
        body: _buildBody(),
      ),
    );
  }

  Widget _buildBody() {
    if (_loading && _group == null) {
      return const Center(child: CircularProgressIndicator());
    }
    if (_error != null && _group == null) {
      return MessageView(
        icon: Icons.cloud_off,
        message: _error.toString(),
        actionLabel: 'Try again',
        onAction: _load,
      );
    }
    return TabBarView(children: [
      _ExpensesTab(expenses: _expenses, onRefresh: _load, onDelete: _deleteExpense),
      _BalancesTab(balances: _balances, onRefresh: _load),
      _SettleUpTab(plan: _plan!, onRefresh: _load, onMarkPaid: _markPaid),
    ]);
  }
}

class _ExpensesTab extends StatelessWidget {
  const _ExpensesTab({required this.expenses, required this.onRefresh, required this.onDelete});

  final List<Expense> expenses;
  final Future<void> Function() onRefresh;
  final void Function(Expense) onDelete;

  static final DateFormat _date = DateFormat('d MMM, h:mm a');

  @override
  Widget build(BuildContext context) {
    if (expenses.isEmpty) {
      return const MessageView(
        icon: Icons.receipt_long_outlined,
        message: 'No expenses yet.\nTap "Add expense" to record who paid for what.',
      );
    }
    final scheme = Theme.of(context).colorScheme;
    return RefreshIndicator(
      onRefresh: onRefresh,
      child: ListView.separated(
        padding: const EdgeInsets.only(bottom: 96),
        itemCount: expenses.length,
        separatorBuilder: (_, __) => const Divider(height: 1),
        itemBuilder: (context, i) {
          final e = expenses[i];
          final subtitle = e.isPayment
              ? 'Settle-up payment · ${_date.format(e.createdAt)}'
              : 'Paid by ${e.paidBy.name} · split ${e.shares.length} ways · ${_date.format(e.createdAt)}';
          return ListTile(
            leading: CircleAvatar(
              backgroundColor: e.isPayment ? scheme.tertiaryContainer : scheme.primaryContainer,
              child: Icon(e.isPayment ? Icons.swap_horiz : Icons.receipt_long),
            ),
            title: Text(e.description),
            subtitle: Text(subtitle),
            trailing: Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                Text(formatPaise(e.amountPaise), style: Theme.of(context).textTheme.titleSmall),
                IconButton(
                  icon: const Icon(Icons.delete_outline),
                  tooltip: 'Delete',
                  onPressed: () => onDelete(e),
                ),
              ],
            ),
          );
        },
      ),
    );
  }
}

class _BalancesTab extends StatelessWidget {
  const _BalancesTab({required this.balances, required this.onRefresh});

  final List<Balance> balances;
  final Future<void> Function() onRefresh;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final positive = theme.brightness == Brightness.dark ? Colors.greenAccent.shade200 : Colors.green.shade700;
    return RefreshIndicator(
      onRefresh: onRefresh,
      child: ListView.separated(
        itemCount: balances.length,
        separatorBuilder: (_, __) => const Divider(height: 1),
        itemBuilder: (context, i) {
          final b = balances[i];
          final String label;
          final Color color;
          if (b.netPaise > 0) {
            label = 'gets back ${formatPaise(b.netPaise)}';
            color = positive;
          } else if (b.netPaise < 0) {
            label = 'owes ${formatPaise(-b.netPaise)}';
            color = theme.colorScheme.error;
          } else {
            label = 'settled up';
            color = theme.colorScheme.outline;
          }
          return ListTile(
            leading: CircleAvatar(child: Text(b.member.name.characters.first.toUpperCase())),
            title: Text(b.member.name),
            trailing: Text(label, style: theme.textTheme.titleSmall?.copyWith(color: color)),
          );
        },
      ),
    );
  }
}

class _SettleUpTab extends StatelessWidget {
  const _SettleUpTab({required this.plan, required this.onRefresh, required this.onMarkPaid});

  final SettlementPlan plan;
  final Future<void> Function() onRefresh;
  final void Function(TransferItem) onMarkPaid;

  @override
  Widget build(BuildContext context) {
    if (plan.transfers.isEmpty) {
      return const MessageView(icon: Icons.check_circle_outline, message: 'Everyone is settled up.');
    }
    final theme = Theme.of(context);
    final saved = plan.unsimplifiedTransferCount - plan.transferCount;
    return RefreshIndicator(
      onRefresh: onRefresh,
      child: ListView(
        padding: const EdgeInsets.fromLTRB(16, 16, 16, 96),
        children: [
          Card(
            color: theme.colorScheme.secondaryContainer,
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    '${plan.transferCount} ${plan.transferCount == 1 ? 'payment settles' : 'payments settle'} everything',
                    style: theme.textTheme.titleMedium,
                  ),
                  const SizedBox(height: 4),
                  Text(
                    saved > 0
                        ? 'Settling every pair directly would take ${plan.unsimplifiedTransferCount}. '
                            'Debt simplification saves $saved.'
                        : 'This is already the shortest plan.',
                    style: theme.textTheme.bodyMedium,
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 8),
          for (final t in plan.transfers)
            Card(
              child: ListTile(
                title: Text('${t.from.name}  →  ${t.to.name}'),
                subtitle: Text(formatPaise(t.amountPaise), style: theme.textTheme.titleMedium),
                trailing: FilledButton.tonal(
                  onPressed: () => onMarkPaid(t),
                  child: const Text('Mark paid'),
                ),
              ),
            ),
        ],
      ),
    );
  }
}
