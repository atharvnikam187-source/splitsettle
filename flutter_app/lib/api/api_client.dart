import 'dart:convert';

import 'package:http/http.dart' as http;

import '../config.dart';
import 'models.dart';

/// An error the user can read, taken from the backend's {"message": ...} body when present.
class ApiException implements Exception {
  final String message;

  ApiException(this.message);

  @override
  String toString() => message;
}

/// Talks to the SplitSettle Spring Boot API.
class ApiClient {
  ApiClient({String? baseUrl, http.Client? client})
      : baseUrl = baseUrl ?? AppConfig.apiBaseUrl,
        _client = client ?? http.Client();

  final String baseUrl;
  final http.Client _client;

  static const Map<String, String> _jsonHeaders = {'Content-Type': 'application/json'};

  Uri _uri(String path) => Uri.parse('$baseUrl$path');

  // ---- Groups ----

  Future<List<GroupSummary>> listGroups() async {
    final data = await _send(() => _client.get(_uri('/api/groups'))) as List;
    return data.map((g) => GroupSummary.fromJson(g as Map<String, dynamic>)).toList();
  }

  Future<GroupDetail> getGroup(int groupId) async {
    final data = await _send(() => _client.get(_uri('/api/groups/$groupId')));
    return GroupDetail.fromJson(data as Map<String, dynamic>);
  }

  Future<GroupDetail> createGroup(String name, List<String> members) async {
    final data = await _send(() => _client.post(
          _uri('/api/groups'),
          headers: _jsonHeaders,
          body: jsonEncode({'name': name, 'members': members}),
        ));
    return GroupDetail.fromJson(data as Map<String, dynamic>);
  }

  Future<void> deleteGroup(int groupId) async {
    await _send(() => _client.delete(_uri('/api/groups/$groupId')));
  }

  // ---- Expenses and payments ----

  Future<List<Expense>> listExpenses(int groupId) async {
    final data = await _send(() => _client.get(_uri('/api/groups/$groupId/expenses'))) as List;
    return data.map((e) => Expense.fromJson(e as Map<String, dynamic>)).toList();
  }

  Future<Expense> addExpense({
    required int groupId,
    required String description,
    required String amount,
    required int paidBy,
    required List<int> participants,
  }) async {
    final data = await _send(() => _client.post(
          _uri('/api/groups/$groupId/expenses'),
          headers: _jsonHeaders,
          body: jsonEncode({
            'description': description,
            'amount': amount,
            'paidBy': paidBy,
            'participants': participants,
          }),
        ));
    return Expense.fromJson(data as Map<String, dynamic>);
  }

  Future<void> deleteExpense(int groupId, int expenseId) async {
    await _send(() => _client.delete(_uri('/api/groups/$groupId/expenses/$expenseId')));
  }

  Future<Expense> recordPayment({
    required int groupId,
    required int from,
    required int to,
    required String amount,
  }) async {
    final data = await _send(() => _client.post(
          _uri('/api/groups/$groupId/payments'),
          headers: _jsonHeaders,
          body: jsonEncode({'from': from, 'to': to, 'amount': amount}),
        ));
    return Expense.fromJson(data as Map<String, dynamic>);
  }

  // ---- Balances and settle-up ----

  Future<List<Balance>> balances(int groupId) async {
    final data = await _send(() => _client.get(_uri('/api/groups/$groupId/balances'))) as List;
    return data.map((b) => Balance.fromJson(b as Map<String, dynamic>)).toList();
  }

  Future<SettlementPlan> settlementPlan(int groupId) async {
    final data = await _send(() => _client.get(_uri('/api/groups/$groupId/settlements')));
    return SettlementPlan.fromJson(data as Map<String, dynamic>);
  }

  // ---- Plumbing ----

  Future<http.Response> _execute(Future<http.Response> Function() request) async {
    try {
      return await request().timeout(const Duration(seconds: 10));
    } catch (_) {
      throw ApiException('Cannot reach the server at $baseUrl. Is the backend running?');
    }
  }

  Future<dynamic> _send(Future<http.Response> Function() request) async {
    final response = await _execute(request);
    final body = utf8.decode(response.bodyBytes);
    if (response.statusCode >= 200 && response.statusCode < 300) {
      return body.isEmpty ? null : jsonDecode(body);
    }

    var message = 'Request failed (${response.statusCode})';
    try {
      final decoded = jsonDecode(body);
      if (decoded is Map && decoded['message'] is String) {
        message = decoded['message'] as String;
      }
    } catch (_) {
      // Not JSON; keep the generic message.
    }
    throw ApiException(message);
  }
}
