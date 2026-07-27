package com.geetest.core.demo

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.geetest.core.demo.ui.component.PaddedButton
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(),
) {
    val text by viewModel.text.collectAsState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var manualToken by remember { mutableStateOf("") }

    Column(modifier = modifier) {
        FlowRow(modifier = Modifier.padding(start = 5.dp, end = 5.dp, bottom = 5.dp)) {
            PaddedButton(onClick = { coroutineScope.launch { viewModel.submitClick(context) } }) {
                Text("submitReceipt")
            }
            PaddedButton(onClick = { coroutineScope.launch { viewModel.fetchClick(context) } }) {
                Text("fetchReceipt")
            }
            PaddedButton(onClick = { coroutineScope.launch { viewModel.verifyClick(context) } }) {
                Text("一键发送验证(测试)")
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = manualToken,
                onValueChange = { manualToken = it },
                label = { Text("手动输入 GeeToken") },
                modifier = Modifier.weight(1f)
            )
            PaddedButton(onClick = { coroutineScope.launch { viewModel.verifyManualToken(manualToken) } }) {
                Text("手动发送")
            }
        }
        TextField(
            value = text,
            onValueChange = {},
            readOnly = true,
            modifier = Modifier
                .fillMaxSize()
                .weight(1F),
        )
    }
}
