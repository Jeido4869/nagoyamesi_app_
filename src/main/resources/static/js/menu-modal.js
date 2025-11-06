// =============================
// メニュー削除モーダル用スクリプト
// =============================

// 「削除フォーム」要素を取得
// <form name="deleteMenuForm"> という名前でフォームを取得している
const deleteMenuForm = document.forms.deleteMenuForm;

// 削除確認メッセージ（モーダルタイトル部分）を取得
// <h5 id="deleteMenuModalLabel"> の中身を書き換える
const deleteMessage = document.getElementById('deleteMenuModalLabel');

// 「削除モーダル」が開かれるときに実行される処理を登録
// Bootstrapの「show.bs.modal」イベントを使って、モーダルが表示される直前に発火
document.getElementById('deleteMenuModal').addEventListener('show.bs.modal', (event) => {

	// モーダルを開くきっかけになったボタン要素を取得
	// 例：<button data-bs-toggle="modal" data-bs-target="#deleteMenuModal" ... >
	let deleteButton = event.relatedTarget;

	// ボタンに埋め込まれているデータ属性（data-*）から情報を取得
	let restaurantId = deleteButton.dataset.restaurantId; // レストランID
	let menuId = deleteButton.dataset.menuId;             // メニューID
	let menuName = deleteButton.dataset.menuName;         // メニュー名

	// フォームの送信先URLを動的に変更
	// 例：/admin/restaurants/3/menus/5/delete のようにする
	deleteMenuForm.action = `/admin/restaurants/${restaurantId}/menus/${menuId}/delete`;

	// モーダルタイトル部分のテキストを変更
	// 例：「ハンバーグ定食」を削除してもよろしいですか？
	deleteMessage.textContent = `「${menuName}」を削除してもよろしいですか？`;
});
