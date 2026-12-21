import 'package:flutter/material.dart';

import 'api/api_client.dart';
import 'screens/groups_screen.dart';

void main() {
  runApp(SplitSettleApp(api: ApiClient()));
}

class SplitSettleApp extends StatelessWidget {
  const SplitSettleApp({super.key, required this.api});

  final ApiClient api;

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'SplitSettle',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        colorSchemeSeed: const Color(0xFF0F766E),
        useMaterial3: true,
      ),
      darkTheme: ThemeData(
        colorSchemeSeed: const Color(0xFF0F766E),
        brightness: Brightness.dark,
        useMaterial3: true,
      ),
      home: GroupsScreen(api: api),
    );
  }
}
