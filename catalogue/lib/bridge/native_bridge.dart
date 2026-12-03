import 'package:flutter/services.dart';

class NativeStatus {
  final bool online;
  final int pendingBookings;

  const NativeStatus({required this.online, required this.pendingBookings});

  factory NativeStatus.fromMap(Map<dynamic, dynamic> map) {
    return NativeStatus(
      online: map['online'] as bool,
      pendingBookings: map['pendingBookings'] as int,
    );
  }
}

class NativeBridge {
  static const _methods = MethodChannel('serveeasy/native');
  static const _events = EventChannel('serveeasy/status');

  Future<String> getToken() async {
    return await _methods.invokeMethod<String>('getToken') ?? '';
  }

  Future<String> getBaseUrl() async {
    return await _methods.invokeMethod<String>('getBaseUrl') ?? '';
  }

  Future<void> serviceSaved() async {
    await _methods.invokeMethod<void>('serviceSaved');
  }

  Stream<NativeStatus> status() {
    return _events.receiveBroadcastStream().map(
      (event) => NativeStatus.fromMap(event as Map<dynamic, dynamic>),
    );
  }
}
