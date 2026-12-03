import 'package:flutter/material.dart';

import '../bridge/native_bridge.dart';

class StatusHeader extends StatelessWidget {
  final Stream<NativeStatus> stream;

  const StatusHeader({super.key, required this.stream});

  @override
  Widget build(BuildContext context) {
    return StreamBuilder<NativeStatus>(
      stream: stream,
      builder: (context, snapshot) {
        final status = snapshot.data;
        final online = status?.online ?? true;
        final pending = status?.pendingBookings ?? 0;
        return Container(
          width: double.infinity,
          color: online ? Colors.green.shade100 : Colors.orange.shade200,
          padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
          child: Text(
            '${online ? 'Online' : 'Offline'}  |  $pending pending bookings',
            style: const TextStyle(color: Colors.black87),
          ),
        );
      },
    );
  }
}
