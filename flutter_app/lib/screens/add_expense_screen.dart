import 'package:flutter/material.dart';

import '../api/api_client.dart';
import '../api/models.dart';
import '../money.dart';
import '../widgets/message_view.dart';

/// Records who paid for something and who shares it. The split is equal; the backend hands out
/// any leftover paise so the shares always add up to the exact amount.
class AddExpenseScreen extends StatefulWidget {
  const AddExpenseScreen({super.key, required this.api, required this.group});

  final ApiClient api;
  final GroupDetail group;

  @override
  State<AddExpenseScreen> createState() => _AddExpenseScreenState();
}

class _AddExpenseScreenState extends State<AddExpenseScreen> {
  final _formKey = GlobalKey<FormState>();
  final _description = TextEditingController();
  final _amount = TextEditingController();
  late int _paidBy;
  late Set<int> _participants;
  bool _saving = false;

  @override
  void initState() {
    super.initState();
    _paidBy = widget.group.members.first.id;
    _participants = widget.group.members.map((m) => m.id).toSet();
    _amount.addListener(() => setState(() {}));
  }

  @override
  void dispose() {
    _description.dispose();
    _amount.dispose();
    super.dispose();
  }

  String? get _sharePreview {
    final paise = amountTextToPaise(_amount.text);
    if (paise == null || paise == 0 || _participants.isEmpty) return null;
    final each = paise ~/ _participants.length;
    final extra = paise % _participants.length;
    final text = '${formatPaise(each)} each';
    return extra == 0 ? text : '$text ($extra paise go to the first $extra)';
  }

  Future<void> _save() async {
    if (!_formKey.currentState!.validate()) return;
    if (_participants.isEmpty) {
      showError(context, 'Choose at least one person to split with');
      return;
    }
    setState(() => _saving = true);
    try {
      await widget.api.addExpense(
        groupId: widget.group.id,
        description: _description.text.trim(),
        amount: _amount.text.trim(),
        paidBy: _paidBy,
        participants: _participants.toList()..sort(),
      );
      if (mounted) Navigator.of(context).pop(true);
    } catch (e) {
      if (mounted) {
        setState(() => _saving = false);
        showError(context, e);
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final members = widget.group.members;
    final preview = _sharePreview;
    return Scaffold(
      appBar: AppBar(title: const Text('Add expense')),
      body: Form(
        key: _formKey,
        child: ListView(
          padding: const EdgeInsets.all(16),
          children: [
            TextFormField(
              controller: _description,
              textCapitalization: TextCapitalization.sentences,
              decoration: const InputDecoration(
                labelText: 'What was it for?',
                hintText: 'Hotel, dinner, cab...',
                border: OutlineInputBorder(),
              ),
              validator: (v) => (v == null || v.trim().isEmpty) ? 'Enter a description' : null,
            ),
            const SizedBox(height: 16),
            TextFormField(
              controller: _amount,
              keyboardType: const TextInputType.numberWithOptions(decimal: true),
              decoration: const InputDecoration(
                labelText: 'Amount',
                prefixText: '₹ ',
                border: OutlineInputBorder(),
              ),
              validator: (v) {
                final paise = amountTextToPaise(v ?? '');
                if (paise == null) return 'Enter an amount like 1250 or 1250.50';
                if (paise == 0) return 'Amount must be more than zero';
                return null;
              },
            ),
            const SizedBox(height: 16),
            DropdownButtonFormField<int>(
              value: _paidBy,
              decoration: const InputDecoration(labelText: 'Paid by', border: OutlineInputBorder()),
              items: [
                for (final m in members) DropdownMenuItem(value: m.id, child: Text(m.name)),
              ],
              onChanged: (id) => setState(() => _paidBy = id ?? _paidBy),
            ),
            const SizedBox(height: 24),
            Row(
              children: [
                Expanded(child: Text('Split equally between', style: Theme.of(context).textTheme.titleSmall)),
                TextButton(
                  onPressed: () => setState(() {
                    _participants = _participants.length == members.length
                        ? <int>{}
                        : members.map((m) => m.id).toSet();
                  }),
                  child: Text(_participants.length == members.length ? 'Clear' : 'Select all'),
                ),
              ],
            ),
            Wrap(
              spacing: 8,
              runSpacing: 8,
              children: [
                for (final m in members)
                  FilterChip(
                    label: Text(m.name),
                    selected: _participants.contains(m.id),
                    onSelected: (on) => setState(() {
                      on ? _participants.add(m.id) : _participants.remove(m.id);
                    }),
                  ),
              ],
            ),
            if (preview != null) ...[
              const SizedBox(height: 12),
              Text(preview, style: Theme.of(context).textTheme.bodyMedium),
            ],
            const SizedBox(height: 32),
            FilledButton.icon(
              onPressed: _saving ? null : _save,
              icon: _saving
                  ? const SizedBox(width: 18, height: 18, child: CircularProgressIndicator(strokeWidth: 2))
                  : const Icon(Icons.check),
              label: const Text('Save expense'),
            ),
          ],
        ),
      ),
    );
  }
}
