import 'package:flutter/material.dart';

import '../api/api_client.dart';
import '../api/models.dart';
import '../widgets/message_view.dart';
import 'group_screen.dart';

/// Home screen: every group, plus a button to create one.
class GroupsScreen extends StatefulWidget {
  const GroupsScreen({super.key, required this.api});

  final ApiClient api;

  @override
  State<GroupsScreen> createState() => _GroupsScreenState();
}

class _GroupsScreenState extends State<GroupsScreen> {
  late Future<List<GroupSummary>> _groups;

  @override
  void initState() {
    super.initState();
    _groups = widget.api.listGroups();
  }

  Future<void> _reload() async {
    final next = widget.api.listGroups();
    setState(() => _groups = next);
    try {
      await next;
    } catch (_) {
      // The FutureBuilder shows the error.
    }
  }

  Future<void> _openGroup(int id, String name) async {
    await Navigator.of(context).push(MaterialPageRoute<void>(
      builder: (_) => GroupScreen(api: widget.api, groupId: id, groupName: name),
    ));
    if (mounted) _reload();
  }

  Future<void> _createGroup() async {
    final created = await showDialog<GroupDetail>(
      context: context,
      builder: (_) => _CreateGroupDialog(api: widget.api),
    );
    if (created != null && mounted) {
      await _openGroup(created.id, created.name);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('SplitSettle')),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: _createGroup,
        icon: const Icon(Icons.group_add),
        label: const Text('New group'),
      ),
      body: FutureBuilder<List<GroupSummary>>(
        future: _groups,
        builder: (context, snapshot) {
          if (snapshot.connectionState != ConnectionState.done) {
            return const Center(child: CircularProgressIndicator());
          }
          if (snapshot.hasError) {
            return MessageView(
              icon: Icons.cloud_off,
              message: snapshot.error.toString(),
              actionLabel: 'Try again',
              onAction: _reload,
            );
          }
          final groups = snapshot.data!;
          if (groups.isEmpty) {
            return const MessageView(
              icon: Icons.groups_outlined,
              message: 'No groups yet.\nCreate one for a trip, a flat or a dinner.',
            );
          }
          return RefreshIndicator(
            onRefresh: _reload,
            child: ListView.separated(
              padding: const EdgeInsets.only(bottom: 96),
              itemCount: groups.length,
              separatorBuilder: (_, __) => const Divider(height: 1),
              itemBuilder: (context, i) {
                final g = groups[i];
                return ListTile(
                  leading: CircleAvatar(child: Text(g.name.characters.first.toUpperCase())),
                  title: Text(g.name),
                  subtitle: Text('${g.memberCount} members'),
                  trailing: const Icon(Icons.chevron_right),
                  onTap: () => _openGroup(g.id, g.name),
                );
              },
            ),
          );
        },
      ),
    );
  }
}

class _CreateGroupDialog extends StatefulWidget {
  const _CreateGroupDialog({required this.api});

  final ApiClient api;

  @override
  State<_CreateGroupDialog> createState() => _CreateGroupDialogState();
}

class _CreateGroupDialogState extends State<_CreateGroupDialog> {
  final _formKey = GlobalKey<FormState>();
  final _name = TextEditingController();
  final _members = TextEditingController();
  bool _saving = false;

  List<String> get _memberNames =>
      _members.text.split(',').map((n) => n.trim()).where((n) => n.isNotEmpty).toList();

  @override
  void dispose() {
    _name.dispose();
    _members.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    if (!_formKey.currentState!.validate()) return;
    setState(() => _saving = true);
    try {
      final group = await widget.api.createGroup(_name.text.trim(), _memberNames);
      if (mounted) Navigator.of(context).pop(group);
    } catch (e) {
      if (mounted) {
        setState(() => _saving = false);
        showError(context, e);
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    return AlertDialog(
      title: const Text('New group'),
      content: Form(
        key: _formKey,
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            TextFormField(
              controller: _name,
              autofocus: true,
              decoration: const InputDecoration(labelText: 'Group name', hintText: 'Goa trip'),
              validator: (v) => (v == null || v.trim().isEmpty) ? 'Enter a name' : null,
            ),
            const SizedBox(height: 12),
            TextFormField(
              controller: _members,
              decoration: const InputDecoration(
                labelText: 'Members',
                hintText: 'Asha, Ravi, Neha',
                helperText: 'Separate names with commas',
              ),
              validator: (_) => _memberNames.length < 2 ? 'Add at least 2 members' : null,
            ),
          ],
        ),
      ),
      actions: [
        TextButton(
          onPressed: _saving ? null : () => Navigator.of(context).pop(),
          child: const Text('Cancel'),
        ),
        FilledButton(
          onPressed: _saving ? null : _submit,
          child: _saving
              ? const SizedBox(width: 18, height: 18, child: CircularProgressIndicator(strokeWidth: 2))
              : const Text('Create'),
        ),
      ],
    );
  }
}
