import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../data/service_model.dart';
import '../state/catalogue_provider.dart';
import 'service_form_screen.dart';

class ServiceDetailScreen extends StatelessWidget {
  final ServiceItem item;

  const ServiceDetailScreen({super.key, required this.item});

  @override
  Widget build(BuildContext context) {
    final current = context.watch<CatalogueProvider>().services.firstWhere(
      (e) => e.id == item.id,
      orElse: () => item,
    );
    return Scaffold(
      appBar: AppBar(
        title: Text(current.name),
        actions: [
          IconButton(
            icon: const Icon(Icons.edit),
            onPressed: () => Navigator.of(context).push(
              MaterialPageRoute(
                builder: (_) => ServiceFormScreen(existing: current),
              ),
            ),
          ),
        ],
      ),
      body: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              'NPR ${current.price.toStringAsFixed(0)}',
              style: Theme.of(context).textTheme.headlineSmall,
            ),
            const SizedBox(height: 12),
            Text(current.description),
            const SizedBox(height: 12),
            SwitchListTile(
              contentPadding: EdgeInsets.zero,
              title: const Text('Active'),
              value: current.active,
              onChanged: (_) =>
                  context.read<CatalogueProvider>().toggleActive(current),
            ),
          ],
        ),
      ),
    );
  }
}
