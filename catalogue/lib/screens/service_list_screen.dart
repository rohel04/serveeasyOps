import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../bridge/native_bridge.dart';
import '../data/service_model.dart';
import '../state/catalogue_provider.dart';
import '../widgets/status_header.dart';
import 'service_detail_screen.dart';
import 'service_form_screen.dart';

class ServiceListScreen extends StatefulWidget {
  final NativeBridge bridge;

  const ServiceListScreen({super.key, required this.bridge});

  @override
  State<ServiceListScreen> createState() => _ServiceListScreenState();
}

class _ServiceListScreenState extends State<ServiceListScreen> {
  late final Stream<NativeStatus> _status = widget.bridge.status();

  @override
  void initState() {
    super.initState();
    Future.microtask(() => context.read<CatalogueProvider>().load());
  }

  @override
  Widget build(BuildContext context) {
    final state = context.watch<CatalogueProvider>();
    return Scaffold(
      appBar: AppBar(title: const Text('Service catalogue')),
      floatingActionButton: FloatingActionButton(
        onPressed: () => Navigator.of(context).push(
          MaterialPageRoute(builder: (_) => const ServiceFormScreen()),
        ),
        child: const Icon(Icons.add),
      ),
      body: Column(
        children: [
          StatusHeader(stream: _status),
          Padding(
            padding: const EdgeInsets.all(12),
            child: TextField(
              decoration: const InputDecoration(
                hintText: 'Search services',
                prefixIcon: Icon(Icons.search),
                border: OutlineInputBorder(),
              ),
              onChanged: state.search,
            ),
          ),
          Expanded(child: _body(context, state)),
        ],
      ),
    );
  }

  Widget _body(BuildContext context, CatalogueProvider state) {
    if (state.loading && state.services.isEmpty) {
      return const Center(child: CircularProgressIndicator());
    }
    if (state.error != null) {
      return Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Text(state.error!),
            TextButton(onPressed: state.load, child: const Text('Retry')),
          ],
        ),
      );
    }
    if (state.services.isEmpty) {
      return const Center(child: Text('No services found'));
    }
    return ListView.builder(
      itemCount: state.services.length,
      itemBuilder: (context, index) {
        final ServiceItem item = state.services[index];
        return ListTile(
          title: Text(item.name),
          subtitle: Text('NPR ${item.price.toStringAsFixed(0)}'),
          trailing: Switch(
            value: item.active,
            onChanged: (_) => state.toggleActive(item),
          ),
          onTap: () => Navigator.of(context).push(
            MaterialPageRoute(
              builder: (_) => ServiceDetailScreen(item: item),
            ),
          ),
        );
      },
    );
  }
}
