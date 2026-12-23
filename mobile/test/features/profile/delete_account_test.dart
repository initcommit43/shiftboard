import 'dart:async';

import 'package:dio/dio.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shiftboard/core/push/push_messaging.dart';
import 'package:shiftboard/core/widgets/app_button.dart';

import '../../support/fake_backend.dart';

const deleteRoute = 'POST /worker/account/delete';
const passwordLabel = 'Passwort zur Bestätigung';

class _RecordingPush extends DisabledPushMessaging {
  int deleted = 0;

  @override
  Future<void> deleteToken() async => deleted++;
}

Finder button(String label) => find.widgetWithText(AppButton, label);

void main() {
  late FakeBackend backend;
  late Map<String, String> stored;
  late _RecordingPush push;

  setUp(() {
    backend = FakeBackend();
    push = _RecordingPush();
    stored = fakeTokenStorage(suffix: '1');
    backend.on('GET /me', (_) => json(currentUser('ACTIVE')));
    backend.on(
      'GET /worker/notification-settings',
      (_) => json({'newShiftsPaused': false}),
    );
  });

  Future<void> openScreen(WidgetTester tester) async {
    await pumpApp(
      tester,
      backend,
      overrides: [pushMessagingProvider.overrideWithValue(push)],
    );
    await tester.tap(find.text('Profil'));
    await tester.pumpAndSettle();
    await scrollToAndTap(tester, button('Konto löschen'));
    await tester.pumpAndSettle();
  }

  Future<void> submit(WidgetTester tester, String password) async {
    await tester.ensureVisible(field(passwordLabel));
    await tester.enterText(field(passwordLabel), password);
    await tester.pump();
    await tester.tap(button('Endgültig löschen'));
    await tester.pumpAndSettle();
  }

  testWidgets('says what the worker loses and asks for the password', (
    tester,
  ) async {
    await openScreen(tester);

    expect(find.text('Konto löschen?'), findsOneWidget);
    expect(find.textContaining('nicht rückgängig'), findsOneWidget);
    expect(
      find.textContaining('alle Nachrichten mit Donau Personal'),
      findsOneWidget,
    );
    expect(find.textContaining('kommende Schichten'), findsOneWidget);
    expect(find.textContaining('ohne deinen Namen'), findsOneWidget);

    await tester.tap(button('Endgültig löschen'));
    await tester.pumpAndSettle();

    expect(find.text('Bitte fülle dieses Feld aus.'), findsOneWidget);
    expect(backend.sent(deleteRoute), isEmpty);
  });

  testWidgets('deletes the account and ends on the login screen', (
    tester,
  ) async {
    backend.on(deleteRoute, (_) => noContent());
    await openScreen(tester);
    await submit(tester, 'geheim-1234');

    expect(backend.sent(deleteRoute).single.data, {'password': 'geheim-1234'});
    expect(find.text('Willkommen zurück'), findsOneWidget);
    expect(find.text('Dein Konto wurde gelöscht.'), findsOneWidget);
    expect(stored, isEmpty);
    expect(push.deleted, 1);
    // The backend ended the session itself.
    expect(backend.sent('POST /auth/logout'), isEmpty);
  });

  for (final status in ['PENDING', 'INACTIVE']) {
    testWidgets('a worker who is $status can go back or delete the account', (
      tester,
    ) async {
      backend.on('GET /me', (_) => json(currentUser(status)));
      backend.on(deleteRoute, (_) => noContent());
      await pumpApp(tester, backend);

      await tester.tap(button('Konto löschen'));
      await tester.pumpAndSettle();
      await tester.binding.handlePopRoute();
      await tester.pumpAndSettle();
      expect(button('Abmelden'), findsOneWidget);

      await tester.tap(button('Konto löschen'));
      await tester.pumpAndSettle();
      await submit(tester, 'geheim-1234');

      expect(backend.sent(deleteRoute), hasLength(1));
      expect(find.text('Willkommen zurück'), findsOneWidget);
      expect(stored, isEmpty);
    });
  }

  testWidgets('a wrong password can be corrected', (tester) async {
    backend.on(
      deleteRoute,
      (_) => problem(
        400,
        'validation_failed',
        fieldErrors: {'password': 'incorrect'},
      ),
    );
    await openScreen(tester);
    await submit(tester, 'falsch');

    expect(find.text('Das Passwort stimmt nicht.'), findsOneWidget);
    expect(stored, isNotEmpty);
    expect(push.deleted, 0);

    backend.on(deleteRoute, (_) => noContent());
    await submit(tester, 'geheim-1234');

    expect(backend.sent(deleteRoute), hasLength(2));
    expect(find.text('Willkommen zurück'), findsOneWidget);
  });

  testWidgets('says why open hours block the deletion', (tester) async {
    backend.on(deleteRoute, (_) => problem(409, 'hours_not_approved'));
    await openScreen(tester);
    await submit(tester, 'geheim-1234');

    expect(
      find.textContaining('Donau Personal hat noch nicht alle deine Stunden'),
      findsOneWidget,
    );
    expect(stored, isNotEmpty);
  });

  testWidgets('says to wait after too many wrong passwords', (tester) async {
    backend.on(deleteRoute, (_) => problem(429, 'too_many_attempts'));
    await openScreen(tester);
    await submit(tester, 'falsch');

    expect(find.textContaining('Zu viele Versuche.'), findsOneWidget);
  });

  testWidgets('keeps the session without a connection', (tester) async {
    backend.on(deleteRoute, offline);
    await openScreen(tester);
    await submit(tester, 'geheim-1234');

    expect(button('Endgültig löschen'), findsOneWidget);
    expect(find.text('Dein Konto wurde gelöscht.'), findsNothing);
    expect(stored, isNotEmpty);
  });

  testWidgets('stays on the screen while the deletion is sent', (tester) async {
    final answer = Completer<ResponseBody>();
    backend.on(deleteRoute, (_) => answer.future);
    await openScreen(tester);
    await tester.enterText(field(passwordLabel), 'geheim-1234');
    await tester.tap(button('Endgültig löschen'));
    await tester.pump();

    await tester.binding.handlePopRoute();
    await tester.pump();
    expect(button('Wird gelöscht …'), findsOneWidget);

    answer.complete(noContent());
    await tester.pumpAndSettle();
    expect(find.text('Willkommen zurück'), findsOneWidget);
  });

  testWidgets('fits the smallest screen with large text', (tester) async {
    await openScreen(tester);
    tester.view.physicalSize = const Size(375, 667);
    tester.view.devicePixelRatio = 1;
    tester.platformDispatcher.textScaleFactorTestValue = 2;
    addTearDown(tester.view.reset);
    addTearDown(tester.platformDispatcher.clearTextScaleFactorTestValue);

    await tester.pumpAndSettle();

    expect(tester.takeException(), isNull);
    expect(button('Endgültig löschen'), findsOneWidget);
  });
}
