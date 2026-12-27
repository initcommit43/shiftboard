import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shiftboard/core/widgets/app_button.dart';

import '../../support/fake_backend.dart';

const _signupLink = 'shiftboard://join/DONAU24';

void main() {
  late FakeBackend backend;

  setUp(() {
    backend = FakeBackend();
    backend.on(
      'GET /signup/DONAU24',
      (_) => json({'agencyName': 'Donau Personal'}),
    );
    backend.on('GET /me', (_) => json(currentUser('ACTIVE')));
    backend.on(
      'GET /worker/notification-settings',
      (_) => json({'newShiftsPaused': false}),
    );
  });

  Future<void> openFromProfile(WidgetTester tester) async {
    fakeTokenStorage(suffix: '1');
    await pumpApp(tester, backend);
    await tester.tap(find.text('Profil'));
    await tester.pumpAndSettle();
    await scrollToAndTap(
      tester,
      find.widgetWithText(AppButton, 'Datenschutzerklärung'),
    );
    await tester.pumpAndSettle();
  }

  testWidgets('opens from the signup form and keeps what was typed', (
    tester,
  ) async {
    fakeTokenStorage();
    await pumpApp(tester, backend, link: _signupLink);
    await tester.enterText(field('Vorname'), 'Lena');

    await scrollToAndTap(tester, find.textContaining('Datenschutzerklärung'));
    await tester.pumpAndSettle();

    expect(
      find.text(
        'Donau Personal ist für deine Daten in dieser App '
        'verantwortlich.',
      ),
      findsOneWidget,
    );

    await tester.binding.handlePopRoute();
    await tester.pumpAndSettle();
    expect(find.text('Lena'), findsOneWidget);
  });

  testWidgets('opens from the profile and says what the worker has to know', (
    tester,
  ) async {
    await openFromProfile(tester);

    expect(find.text('Was gespeichert wird und wozu'), findsOneWidget);
    expect(find.textContaining('Geburtsdatum'), findsOneWidget);
    expect(find.textContaining('gefehlt hast'), findsOneWidget);
    expect(find.textContaining('können deinen Namen sehen'), findsOneWidget);
    expect(find.textContaining('„Konto löschen“'), findsOneWidget);
    expect(find.textContaining('[Anschrift der Agentur]'), findsOneWidget);

    await tester.binding.handlePopRoute();
    await tester.pumpAndSettle();
    expect(find.widgetWithText(AppButton, 'Abmelden'), findsOneWidget);
  });

  testWidgets('is there in English', (tester) async {
    fakeTokenStorage();
    await pumpApp(
      tester,
      backend,
      link: '$_signupLink/privacy',
      locale: const Locale('en', 'US'),
    );

    expect(find.text('Privacy notice'), findsOneWidget);
    expect(find.textContaining('Clients can see your name'), findsOneWidget);
    expect(find.textContaining('Delete account'), findsOneWidget);
    expect(find.textContaining('[Address of the agency]'), findsOneWidget);
  });

  testWidgets('says when a link has an invitation that is not valid', (
    tester,
  ) async {
    fakeTokenStorage();
    backend.on(
      'GET /signup/DONAU24',
      (_) => problem(404, 'signup_code_unknown'),
    );
    await pumpApp(tester, backend, link: '$_signupLink/privacy');

    expect(find.text('Datenschutzerklärung'), findsNothing);
    expect(find.widgetWithText(AppButton, 'Zur Anmeldung'), findsOneWidget);
  });

  testWidgets('fits the smallest screen with large text', (tester) async {
    await openFromProfile(tester);
    tester.view.physicalSize = const Size(375, 667);
    tester.view.devicePixelRatio = 1;
    tester.platformDispatcher.textScaleFactorTestValue = 2;
    addTearDown(tester.view.reset);
    addTearDown(tester.platformDispatcher.clearTextScaleFactorTestValue);

    await tester.pumpAndSettle();

    expect(tester.takeException(), isNull);
    expect(find.text('Datenschutzerklärung'), findsOneWidget);
  });
}
