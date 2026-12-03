import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:serveeasy_catalogue/bridge/native_bridge.dart';
import 'package:serveeasy_catalogue/widgets/status_header.dart';

void main() {
  testWidgets('header shows offline state and pending count', (tester) async {
    final stream = Stream.value(
      const NativeStatus(online: false, pendingBookings: 4),
    );
    await tester.pumpWidget(
      MaterialApp(home: Scaffold(body: StatusHeader(stream: stream))),
    );
    await tester.pump();
    expect(find.text('Offline  |  4 pending bookings'), findsOneWidget);
  });
}
