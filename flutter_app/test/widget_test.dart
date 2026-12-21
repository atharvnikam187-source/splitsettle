import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:splitsettle_app/api/api_client.dart';
import 'package:splitsettle_app/main.dart';

void main() {
  testWidgets('shows the empty state when there are no groups', (tester) async {
    final api = ApiClient(
      baseUrl: 'http://test',
      client: MockClient((request) async => http.Response('[]', 200)),
    );

    await tester.pumpWidget(SplitSettleApp(api: api));
    await tester.pumpAndSettle();

    expect(find.textContaining('No groups yet'), findsOneWidget);
    expect(find.text('New group'), findsOneWidget);
  });

  testWidgets('lists groups returned by the API', (tester) async {
    final api = ApiClient(
      baseUrl: 'http://test',
      client: MockClient((request) async => http.Response(
            '[{"id":1,"name":"Goa trip","memberCount":3,"createdAt":"2026-12-21T06:00:00Z"}]',
            200,
          )),
    );

    await tester.pumpWidget(SplitSettleApp(api: api));
    await tester.pumpAndSettle();

    expect(find.text('Goa trip'), findsOneWidget);
    expect(find.text('3 members'), findsOneWidget);
  });
}
